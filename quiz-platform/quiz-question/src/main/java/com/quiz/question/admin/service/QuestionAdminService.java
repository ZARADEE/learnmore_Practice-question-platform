package com.quiz.question.admin.service;

import com.quiz.common.cache.CacheService;
import com.quiz.common.exception.BusinessException;
import com.quiz.question.admin.dto.ImportQuestionsResult;
import com.quiz.question.admin.dto.QuestionAdminDTO;
import com.quiz.question.admin.dto.QuestionOptionPayload;
import com.quiz.question.admin.dto.SaveQuestionRequest;
import com.quiz.question.admin.entity.QuestionOptionRecord;
import com.quiz.question.admin.entity.QuestionRecord;
import com.quiz.question.admin.repository.QuestionAdminRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuestionAdminService {

    private static final String PRACTICE_QUESTION_CACHE_PREFIX = "practice:questions:";
    private static final List<String> ALLOWED_TYPES = List.of(
            "SINGLE_CHOICE",
            "MULTIPLE_CHOICE",
            "TRUE_FALSE",
            "FILL_BLANK",
            "SHORT_ANSWER"
    );

    private static final List<String> ALLOWED_DIFFICULTIES = List.of("EASY", "MEDIUM", "HARD");

    private final QuestionAdminRepository questionAdminRepository;
    private final CacheService cacheService;

    public List<QuestionAdminDTO> listQuestions(String courseId, String type, String difficulty, String keyword) {
        return questionAdminRepository.findAll().stream()
                .filter(question -> !StringUtils.hasText(courseId) || courseId.equals(question.getCourseId()))
                .filter(question -> !StringUtils.hasText(type) || type.equals(question.getType()))
                .filter(question -> !StringUtils.hasText(difficulty) || difficulty.equals(question.getDifficulty()))
                .filter(question -> matchesKeyword(question, keyword))
                .sorted(Comparator.comparing(
                        QuestionRecord::getCreateTime,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .map(this::toDTO)
                .toList();
    }

    public QuestionAdminDTO createQuestion(SaveQuestionRequest request) {
        QuestionRecord question = new QuestionRecord();
        apply(question, request);
        QuestionAdminDTO saved = toDTO(questionAdminRepository.save(question));
        evictQuestionCache(saved.getCourseId());
        return saved;
    }

    public QuestionAdminDTO updateQuestion(String id, SaveQuestionRequest request) {
        QuestionRecord question = questionAdminRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question not found"));
        apply(question, request);
        QuestionAdminDTO saved = toDTO(questionAdminRepository.save(question));
        evictQuestionCache(saved.getCourseId());
        return saved;
    }

    public void deleteQuestion(String id) {
        QuestionRecord question = questionAdminRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question not found"));
        questionAdminRepository.deleteById(id);
        evictQuestionCache(question.getCourseId());
    }

    public ImportQuestionsResult importQuestions(String courseId, List<SaveQuestionRequest> questions) {
        int success = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            SaveQuestionRequest request = questions.get(i);
            try {
                request.setCourseId(courseId);
                createQuestion(request);
                success++;
            } catch (Exception ex) {
                failed++;
                errors.add("Question " + (i + 1) + " import failed: " + ex.getMessage());
            }
        }

        evictQuestionCache(courseId);

        return new ImportQuestionsResult(questions.size(), success, failed, errors);
    }

    public long countQuestions() {
        return questionAdminRepository.count();
    }

    public long countByCourseId(String courseId) {
        return questionAdminRepository.countByCourseId(courseId);
    }

    public long countByCourseIdAndType(String courseId, String type) {
        return questionAdminRepository.countByCourseIdAndType(courseId, type);
    }

    public Map<String, Long> countByCourseIdGroupedByType(String courseId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        ALLOWED_TYPES.forEach(type -> counts.put(type, 0L));

        if (!StringUtils.hasText(courseId)) {
            return counts;
        }

        List<QuestionRecord> questions = questionAdminRepository.findByCourseId(courseId.trim());
        for (QuestionRecord question : questions) {
            String normalizedType = question.getType();
            if (!StringUtils.hasText(normalizedType)) {
                continue;
            }
            counts.computeIfPresent(normalizedType.trim(), (key, value) -> value + 1);
        }
        return counts;
    }

    public List<QuestionRecord> getRandomQuestionsByTypeAndCourse(String courseId, String type, int count) {
        if (count <= 0) {
            return List.of();
        }
        if (!StringUtils.hasText(courseId)) {
            throw new BusinessException("Course id is required");
        }
        if (!StringUtils.hasText(type)) {
            throw new BusinessException("Question type is required");
        }

        List<QuestionRecord> questions = new ArrayList<>(
                questionAdminRepository.findByCourseIdAndType(courseId.trim(), type.trim())
        );
        Collections.shuffle(questions);
        return questions.stream()
                .limit(count)
                .toList();
    }

    public List<QuestionRecord> getQuestionsByIds(List<String> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return List.of();
        }

        Map<String, Integer> orderMap = new LinkedHashMap<>();
        for (int i = 0; i < questionIds.size(); i++) {
            String questionId = questionIds.get(i);
            if (StringUtils.hasText(questionId) && !orderMap.containsKey(questionId)) {
                orderMap.put(questionId, i);
            }
        }

        return questionAdminRepository.findAllById(orderMap.keySet()).stream()
                .sorted(Comparator.comparingInt(question -> orderMap.getOrDefault(question.getId(), Integer.MAX_VALUE)))
                .toList();
    }

    private void apply(QuestionRecord question, SaveQuestionRequest request) {
        validateRequest(request);

        question.setCourseId(request.getCourseId().trim());
        question.setType(request.getType().trim());
        question.setDifficulty(request.getDifficulty().trim());
        question.setScore(request.getScore());
        question.setContent(request.getContent().trim());
        question.setAnswer(request.getAnswer().trim());
        question.setAnswerAnalysis(StringUtils.hasText(request.getAnswerAnalysis()) ? request.getAnswerAnalysis().trim() : "");
        question.setTags(request.getTags() == null ? new ArrayList<>() : request.getTags().stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList());
        question.setOptions(request.getOptions() == null ? new ArrayList<>() : request.getOptions().stream()
                .map(option -> {
                    QuestionOptionRecord record = new QuestionOptionRecord();
                    record.setKey(option.getKey().trim());
                    record.setContent(option.getContent().trim());
                    return record;
                })
                .toList());
    }

    private void validateRequest(SaveQuestionRequest request) {
        if (!ALLOWED_TYPES.contains(request.getType())) {
            throw new BusinessException("Unsupported question type");
        }
        if (!ALLOWED_DIFFICULTIES.contains(request.getDifficulty())) {
            throw new BusinessException("Unsupported difficulty");
        }

        boolean choiceQuestion = List.of("SINGLE_CHOICE", "MULTIPLE_CHOICE").contains(request.getType());
        if (choiceQuestion && (request.getOptions() == null || request.getOptions().size() < 2)) {
            throw new BusinessException("Choice questions need at least two options");
        }
    }

    private boolean matchesKeyword(QuestionRecord question, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }

        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        if (question.getContent() != null && question.getContent().toLowerCase(Locale.ROOT).contains(normalized)) {
            return true;
        }
        return question.getAnswer() != null && question.getAnswer().toLowerCase(Locale.ROOT).contains(normalized);
    }

    private void evictQuestionCache(String courseId) {
        if (!StringUtils.hasText(courseId)) {
            return;
        }
        cacheService.deleteByPattern(PRACTICE_QUESTION_CACHE_PREFIX + courseId.trim() + ":*");
    }

    private QuestionAdminDTO toDTO(QuestionRecord question) {
        QuestionAdminDTO dto = new QuestionAdminDTO();
        dto.setId(question.getId());
        dto.setCourseId(question.getCourseId());
        dto.setType(question.getType());
        dto.setDifficulty(question.getDifficulty());
        dto.setScore(question.getScore());
        dto.setContent(question.getContent());
        dto.setAnswer(question.getAnswer());
        dto.setAnswerAnalysis(question.getAnswerAnalysis());
        dto.setTags(question.getTags());
        dto.setCreateTime(question.getCreateTime());
        dto.setOptions(question.getOptions().stream().map(option -> {
            QuestionOptionPayload payload = new QuestionOptionPayload();
            payload.setKey(option.getKey());
            payload.setContent(option.getContent());
            return payload;
        }).toList());
        return dto;
    }
}
