package com.quiz.practice.service;

import com.quiz.common.cache.CacheService;
import com.quiz.common.cache.RankingService;
import com.quiz.common.exception.BusinessException;
import com.quiz.practice.dto.PracticeProgressDTO;
import com.quiz.practice.dto.PracticeQuestionDTO;
import com.quiz.practice.dto.SubmitPracticeRequest;
import com.quiz.practice.dto.SubmitPracticeResultDTO;
import com.quiz.practice.dto.WrongBookItemDTO;
import com.quiz.practice.entity.PracticeProgressRecord;
import com.quiz.practice.entity.WrongQuestionRecord;
import com.quiz.practice.repository.PracticeProgressRepository;
import com.quiz.practice.repository.WrongQuestionRepository;
import com.quiz.question.admin.dto.QuestionOptionPayload;
import com.quiz.question.admin.entity.QuestionOptionRecord;
import com.quiz.question.admin.entity.QuestionRecord;
import com.quiz.question.admin.repository.QuestionAdminRepository;
import com.quiz.user.entity.User;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class PracticeService {

    private static final String QUESTION_CACHE_PREFIX = "practice:questions:";
    private static final long QUESTION_CACHE_TTL_MINUTES = 10;

    private final QuestionAdminRepository questionAdminRepository;
    private final PracticeProgressRepository practiceProgressRepository;
    private final WrongQuestionRepository wrongQuestionRepository;
    private final CacheService cacheService;
    private final RankingService rankingService;

    public PracticeProgressDTO getProgress(User user, String courseId) {
        PracticeProgressRecord progress = getOrCreateProgress(user.getId(), courseId);
        refreshDailyCounter(progress);
        practiceProgressRepository.save(progress);
        return toProgressDTO(progress);
    }

    public PracticeQuestionDTO getNextQuestion(User user, String courseId) {
        List<PracticeQuestionSnapshot> questions = loadQuestions(courseId, null, null);
        PracticeProgressRecord progress = getOrCreateProgress(user.getId(), courseId);
        refreshDailyCounter(progress);
        int index = progress.getSequentialIndex() % questions.size();
        PracticeQuestionSnapshot currentQuestion = questions.get(index);
        activateCurrentQuestion(progress, currentQuestion.getId(), "SEQUENTIAL");
        practiceProgressRepository.save(progress);
        return toQuestionDTO(currentQuestion);
    }

    public PracticeQuestionDTO getRandomQuestion(User user, String courseId, String difficulty, List<String> tags) {
        List<PracticeQuestionSnapshot> questions = loadQuestions(courseId, difficulty, tags);
        PracticeProgressRecord progress = getOrCreateProgress(user.getId(), courseId);
        refreshDailyCounter(progress);

        List<PracticeQuestionSnapshot> untouched = questions.stream()
                .filter(question -> !progress.getCompletedQuestionIds().contains(question.getId()))
                .toList();
        List<PracticeQuestionSnapshot> candidates = untouched.isEmpty() ? questions : untouched;
        PracticeQuestionSnapshot currentQuestion = candidates.get(0);
        activateCurrentQuestion(progress, currentQuestion.getId(), "RANDOM");
        practiceProgressRepository.save(progress);
        return toQuestionDTO(currentQuestion);
    }

    @Transactional
    public SubmitPracticeResultDTO submit(User user, SubmitPracticeRequest request) {
        QuestionRecord question = questionAdminRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new BusinessException("Question not found"));

        if (!request.getCourseId().equals(question.getCourseId())) {
            throw new BusinessException("Question does not belong to the selected course");
        }

        PracticeProgressRecord progress = getOrCreateProgress(user.getId(), request.getCourseId());
        refreshDailyCounter(progress);
        ensureCurrentQuestionMatches(progress, request);

        if (progress.isCurrentQuestionSubmitted()) {
            boolean currentQuestionCorrect = progress.getCurrentQuestionCorrect() != null
                    ? progress.getCurrentQuestionCorrect()
                    : judgeAnswer(question, request.getAnswer());
            return buildSubmitResult(question, currentQuestionCorrect, progress);
        }

        boolean correct = judgeAnswer(question, request.getAnswer());
        progress.setTotalAttempted(progress.getTotalAttempted() + 1);
        progress.setTodayCount(progress.getTodayCount() + 1);

        if (!progress.getCompletedQuestionIds().contains(question.getId())) {
            progress.getCompletedQuestionIds().add(question.getId());
        }

        if ("SEQUENTIAL".equalsIgnoreCase(request.getMode())) {
            progress.setSequentialIndex(progress.getSequentialIndex() + 1);
        }

        if (correct) {
            progress.setTotalCorrect(progress.getTotalCorrect() + 1);
            progress.setStreakCount(progress.getStreakCount() + 1);
            progress.setBestStreak(Math.max(progress.getBestStreak(), progress.getStreakCount()));
        } else {
            progress.setTotalWrong(progress.getTotalWrong() + 1);
            progress.setStreakCount(0);
            upsertWrongQuestion(user.getId(), question, request.getAnswer());
        }

        progress.setCurrentQuestionSubmitted(true);
        progress.setCurrentQuestionCorrect(correct);
        practiceProgressRepository.save(progress);
        refreshPracticeRanking(user.getId());
        return buildSubmitResult(question, correct, progress);
    }

    public List<WrongBookItemDTO> listWrongBook(User user, String courseId) {
        List<WrongQuestionRecord> wrongQuestions = StringUtils.hasText(courseId)
                ? wrongQuestionRepository.findByUserIdAndCourseIdOrderByLastWrongAtDesc(user.getId(), courseId.trim())
                : wrongQuestionRepository.findByUserIdOrderByLastWrongAtDesc(user.getId());

        return wrongQuestions.stream().map(this::toWrongBookItemDTO).toList();
    }

    private List<PracticeQuestionSnapshot> loadQuestions(String courseId, String difficulty, List<String> tags) {
        if (!StringUtils.hasText(courseId)) {
            throw new BusinessException("Course id is required");
        }

        String cacheKey = buildQuestionCacheKey(courseId, difficulty, tags);
        PracticeQuestionCacheValue cached = cacheService.get(cacheKey, PracticeQuestionCacheValue.class);
        if (cached != null && cached.getQuestions() != null && !cached.getQuestions().isEmpty()) {
            return cached.getQuestions();
        }

        List<PracticeQuestionSnapshot> questions = questionAdminRepository.findByCourseId(courseId.trim()).stream()
                .filter(question -> !StringUtils.hasText(difficulty) || difficulty.equalsIgnoreCase(question.getDifficulty()))
                .filter(question -> tags == null || tags.isEmpty() || matchesAnyTag(question.getTags(), tags))
                .sorted(Comparator.comparing(
                        QuestionRecord::getCreateTime,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .map(this::toSnapshot)
                .toList();

        if (questions.isEmpty()) {
            throw new BusinessException("No practice questions are available for the current course");
        }

        PracticeQuestionCacheValue cacheValue = new PracticeQuestionCacheValue();
        cacheValue.setQuestions(new ArrayList<>(questions));
        cacheService.set(cacheKey, cacheValue, QUESTION_CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        return questions;
    }

    private String buildQuestionCacheKey(String courseId, String difficulty, List<String> tags) {
        String difficultyToken = StringUtils.hasText(difficulty)
                ? difficulty.trim().toUpperCase(Locale.ROOT)
                : "ALL";
        String tagToken = tags == null || tags.isEmpty()
                ? "ALL"
                : tags.stream()
                        .filter(StringUtils::hasText)
                        .map(tag -> tag.trim().toLowerCase(Locale.ROOT))
                        .sorted()
                        .collect(Collectors.joining("|"));
        return QUESTION_CACHE_PREFIX + courseId.trim() + ":" + difficultyToken + ":" + tagToken;
    }

    private boolean matchesAnyTag(List<String> questionTags, List<String> expectedTags) {
        if (questionTags == null || questionTags.isEmpty()) {
            return false;
        }

        List<String> normalizedExpected = expectedTags.stream()
                .filter(StringUtils::hasText)
                .map(tag -> tag.trim().toLowerCase(Locale.ROOT))
                .toList();
        return questionTags.stream()
                .filter(StringUtils::hasText)
                .map(tag -> tag.trim().toLowerCase(Locale.ROOT))
                .anyMatch(normalizedExpected::contains);
    }

    private PracticeProgressRecord getOrCreateProgress(String userId, String courseId) {
        return practiceProgressRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseGet(() -> {
                    PracticeProgressRecord progress = new PracticeProgressRecord();
                    progress.setUserId(userId);
                    progress.setCourseId(courseId);
                    progress.setLastPracticeDate(LocalDate.now());
                    return progress;
                });
    }

    private void refreshDailyCounter(PracticeProgressRecord progress) {
        LocalDate today = LocalDate.now();
        if (progress.getLastPracticeDate() == null || !today.equals(progress.getLastPracticeDate())) {
            progress.setLastPracticeDate(today);
            progress.setTodayCount(0);
        }
    }

    private void activateCurrentQuestion(PracticeProgressRecord progress, String questionId, String mode) {
        progress.setCurrentQuestionId(questionId);
        progress.setCurrentQuestionMode(mode);
        progress.setCurrentQuestionSubmitted(false);
        progress.setCurrentQuestionCorrect(null);
    }

    private void ensureCurrentQuestionMatches(PracticeProgressRecord progress, SubmitPracticeRequest request) {
        if (!StringUtils.hasText(progress.getCurrentQuestionId())) {
            throw new BusinessException("Please fetch the question before submitting an answer");
        }

        if (!request.getQuestionId().equals(progress.getCurrentQuestionId())) {
            throw new BusinessException("The current question has changed, please fetch it again");
        }

        if (StringUtils.hasText(progress.getCurrentQuestionMode())
                && !progress.getCurrentQuestionMode().equalsIgnoreCase(request.getMode())) {
            throw new BusinessException("The practice mode has changed, please fetch the question again");
        }
    }

    private boolean judgeAnswer(QuestionRecord question, String answer) {
        boolean multipleChoice = "MULTIPLE_CHOICE".equalsIgnoreCase(question.getType());
        boolean fillBlank = "FILL_BLANK".equalsIgnoreCase(question.getType());
        String normalizedAnswer = normalizeAnswer(answer, multipleChoice, fillBlank);
        String correctAnswer = normalizeAnswer(question.getAnswer(), multipleChoice, fillBlank);
        return normalizedAnswer.equalsIgnoreCase(correctAnswer);
    }

    private String normalizeAnswer(String answer, boolean multipleChoice, boolean fillBlank) {
        if (!StringUtils.hasText(answer)) {
            return "";
        }

        String normalized = answer.trim()
                .toUpperCase(Locale.ROOT)
                .replace('，', ',');

        if (fillBlank) {
            return normalized.replaceAll("\\s+", "");
        }

        if (!multipleChoice) {
            return normalized;
        }

        return List.of(normalized.split(",")).stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .sorted()
                .collect(Collectors.joining(","));
    }

    private void upsertWrongQuestion(String userId, QuestionRecord question, String studentAnswer) {
        WrongQuestionRecord wrongQuestion = wrongQuestionRepository
                .findByUserIdAndCourseIdAndQuestionId(userId, question.getCourseId(), question.getId())
                .orElseGet(() -> {
                    WrongQuestionRecord record = new WrongQuestionRecord();
                    record.setUserId(userId);
                    record.setCourseId(question.getCourseId());
                    record.setQuestionId(question.getId());
                    record.setType(question.getType());
                    record.setDifficulty(question.getDifficulty());
                    record.setScore(question.getScore());
                    record.setContent(question.getContent());
                    record.setOptions(question.getOptions() == null ? new ArrayList<>() : new ArrayList<>(question.getOptions()));
                    record.setAnswer(question.getAnswer());
                    record.setAnswerAnalysis(question.getAnswerAnalysis());
                    record.setTags(question.getTags() == null ? new ArrayList<>() : new ArrayList<>(question.getTags()));
                    return record;
                });

        wrongQuestion.setStudentAnswer(studentAnswer);
        wrongQuestion.setWrongCount(wrongQuestion.getWrongCount() + 1);
        wrongQuestion.setLastWrongAt(LocalDateTime.now());
        wrongQuestionRepository.save(wrongQuestion);
    }

    private SubmitPracticeResultDTO buildSubmitResult(QuestionRecord question, boolean correct, PracticeProgressRecord progress) {
        SubmitPracticeResultDTO result = new SubmitPracticeResultDTO();
        result.setCorrect(correct);
        result.setCorrectAnswer(question.getAnswer());
        result.setAnswerAnalysis(question.getAnswerAnalysis());
        result.setProgress(toProgressDTO(progress));
        return result;
    }

    private void refreshPracticeRanking(String userId) {
        List<PracticeProgressRecord> allProgress = practiceProgressRepository.findByUserId(userId);
        int totalAttempted = allProgress.stream().mapToInt(PracticeProgressRecord::getTotalAttempted).sum();
        int totalCorrect = allProgress.stream().mapToInt(PracticeProgressRecord::getTotalCorrect).sum();
        int totalWrong = allProgress.stream().mapToInt(PracticeProgressRecord::getTotalWrong).sum();
        int bestStreak = allProgress.stream().mapToInt(PracticeProgressRecord::getBestStreak).max().orElse(0);

        double score = Math.max(0, totalCorrect * 10.0 + totalAttempted + bestStreak * 5.0 - totalWrong * 2.0);
        rankingService.updatePracticeScore(userId, score);
    }

    private PracticeProgressDTO toProgressDTO(PracticeProgressRecord progress) {
        PracticeProgressDTO dto = new PracticeProgressDTO();
        dto.setTotalAttempted(progress.getTotalAttempted());
        dto.setTotalCorrect(progress.getTotalCorrect());
        dto.setAccuracyRate(progress.getTotalAttempted() == 0
                ? 0
                : (double) progress.getTotalCorrect() / progress.getTotalAttempted());
        dto.setStreakCount(progress.getStreakCount());
        dto.setBestStreak(progress.getBestStreak());
        dto.setTotalWrong(progress.getTotalWrong());
        dto.setTodayCount(progress.getTodayCount());
        dto.setCompletedCount(progress.getCompletedQuestionIds().size());
        return dto;
    }

    private PracticeQuestionDTO toQuestionDTO(PracticeQuestionSnapshot question) {
        PracticeQuestionDTO dto = new PracticeQuestionDTO();
        dto.setId(question.getId());
        dto.setCourseId(question.getCourseId());
        dto.setType(question.getType());
        dto.setDifficulty(question.getDifficulty());
        dto.setScore(question.getScore());
        dto.setContent(question.getContent());
        dto.setAnswer(question.getAnswer());
        dto.setAnswerAnalysis(question.getAnswerAnalysis());
        dto.setTags(question.getTags() == null ? List.of() : question.getTags());
        dto.setOptions(question.getOptions() == null ? List.of() : question.getOptions().stream().map(this::toOptionPayload).toList());
        return dto;
    }

    private WrongBookItemDTO toWrongBookItemDTO(WrongQuestionRecord record) {
        WrongBookItemDTO dto = new WrongBookItemDTO();
        dto.setId(record.getQuestionId());
        dto.setCourseId(record.getCourseId());
        dto.setType(record.getType());
        dto.setDifficulty(record.getDifficulty());
        dto.setScore(record.getScore());
        dto.setContent(record.getContent());
        dto.setAnswer(record.getAnswer());
        dto.setAnswerAnalysis(record.getAnswerAnalysis());
        dto.setTags(record.getTags() == null ? List.of() : record.getTags());
        dto.setStudentAnswer(record.getStudentAnswer());
        dto.setWrongCount(record.getWrongCount());
        dto.setLastWrongAt(record.getLastWrongAt());
        dto.setOptions(record.getOptions() == null ? List.of() : record.getOptions().stream().map(this::toOptionPayload).toList());
        return dto;
    }

    private QuestionOptionPayload toOptionPayload(QuestionOptionRecord option) {
        QuestionOptionPayload payload = new QuestionOptionPayload();
        payload.setKey(option.getKey());
        payload.setContent(option.getContent());
        return payload;
    }

    private QuestionOptionPayload toOptionPayload(PracticeQuestionOptionSnapshot option) {
        QuestionOptionPayload payload = new QuestionOptionPayload();
        payload.setKey(option.getKey());
        payload.setContent(option.getContent());
        return payload;
    }

    private PracticeQuestionSnapshot toSnapshot(QuestionRecord question) {
        PracticeQuestionSnapshot snapshot = new PracticeQuestionSnapshot();
        snapshot.setId(question.getId());
        snapshot.setCourseId(question.getCourseId());
        snapshot.setType(question.getType());
        snapshot.setDifficulty(question.getDifficulty());
        snapshot.setScore(question.getScore());
        snapshot.setContent(question.getContent());
        snapshot.setAnswer(question.getAnswer());
        snapshot.setAnswerAnalysis(question.getAnswerAnalysis());
        snapshot.setTags(question.getTags() == null ? List.of() : new ArrayList<>(question.getTags()));
        snapshot.setOptions(question.getOptions() == null
                ? List.of()
                : question.getOptions().stream().map(option -> {
                    PracticeQuestionOptionSnapshot optionSnapshot = new PracticeQuestionOptionSnapshot();
                    optionSnapshot.setKey(option.getKey());
                    optionSnapshot.setContent(option.getContent());
                    return optionSnapshot;
                }).toList());
        return snapshot;
    }

    @Data
    public static class PracticeQuestionCacheValue {
        private List<PracticeQuestionSnapshot> questions = new ArrayList<>();
    }

    @Data
    public static class PracticeQuestionSnapshot {
        private String id;
        private String courseId;
        private String type;
        private String difficulty;
        private Integer score;
        private String content;
        private List<PracticeQuestionOptionSnapshot> options = new ArrayList<>();
        private String answer;
        private String answerAnalysis;
        private List<String> tags = new ArrayList<>();
    }

    @Data
    public static class PracticeQuestionOptionSnapshot {
        private String key;
        private String content;
    }
}
