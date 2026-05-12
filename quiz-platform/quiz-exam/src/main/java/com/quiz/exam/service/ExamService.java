package com.quiz.exam.service;

import com.quiz.common.cache.RankingService;
import com.quiz.common.cache.RateLimiter;
import com.quiz.common.exception.BusinessException;
import com.quiz.course.entity.Course;
import com.quiz.course.service.CourseService;
import com.quiz.exam.dto.ExamDTO;
import com.quiz.exam.dto.ExamDetailDTO;
import com.quiz.exam.dto.ExamQuestionDetailDTO;
import com.quiz.exam.dto.ExamQuestionOptionDTO;
import com.quiz.exam.dto.ExamSectionDTO;
import com.quiz.exam.dto.GenerateExamRequest;
import com.quiz.exam.dto.SaveExamRequest;
import com.quiz.exam.dto.StudentExamDTO;
import com.quiz.exam.dto.SubmitExamRequest;
import com.quiz.exam.entity.Exam;
import com.quiz.exam.entity.ExamQuestionResult;
import com.quiz.exam.entity.ExamResult;
import com.quiz.exam.entity.ExamSection;
import com.quiz.exam.entity.PaperQuestion;
import com.quiz.exam.repository.ExamRepository;
import com.quiz.exam.repository.ExamResultRepository;
import com.quiz.exam.repository.PaperQuestionRepository;
import com.quiz.question.admin.entity.QuestionOptionRecord;
import com.quiz.question.admin.entity.QuestionRecord;
import com.quiz.question.admin.service.QuestionAdminService;
import com.quiz.user.entity.User;
import com.quiz.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final ExamRepository examRepository;
    private final PaperQuestionRepository paperQuestionRepository;
    private final CourseService courseService;
    private final QuestionAdminService questionAdminService;
    private final ExamResultRepository examResultRepository;
    private final UserService userService;
    private final RateLimiter rateLimiter;
    private final RankingService rankingService;

    public List<ExamDTO> listExams(String keyword) {
        return examRepository.findAll().stream()
                .filter(exam -> !StringUtils.hasText(keyword)
                        || exam.getName().toLowerCase(Locale.ROOT).contains(keyword.trim().toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(
                        Exam::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .map(this::toDTO)
                .toList();
    }

    @Transactional
    public ExamDTO createExam(SaveExamRequest request) {
        Exam exam = new Exam();
        applySaveRequest(exam, request);
        exam.setGenerationMode("MANUAL");
        List<PaperQuestion> paperQuestions = buildPaperQuestions(exam.getCourseId(), exam.getSections());
        Exam savedExam = examRepository.save(exam);
        replacePaperQuestions(savedExam.getId(), paperQuestions);
        return toDTO(savedExam);
    }

    @Transactional
    public ExamDTO updateExam(String id, SaveExamRequest request) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Exam not found"));
        applySaveRequest(exam, request);
        List<PaperQuestion> paperQuestions = buildPaperQuestions(exam.getCourseId(), exam.getSections());
        Exam savedExam = examRepository.save(exam);
        replacePaperQuestions(savedExam.getId(), paperQuestions);
        return toDTO(savedExam);
    }

    @Transactional
    public ExamDTO generateExam(GenerateExamRequest request) {
        Course course = courseService.getCourse(request.getCourseId());
        List<ExamSectionDTO> plannedSections = planSections(request);

        List<ExamSection> sections = plannedSections.stream()
                .filter(section -> section.getCount() > 0)
                .map(section -> createSection(section.getType(), section.getCount(), section.getScorePerQuestion()))
                .toList();

        Exam exam = new Exam();
        exam.setName(request.getName().trim());
        exam.setCourseId(course.getId());
        exam.setDuration(request.getDuration());
        exam.setStatus("DRAFT");
        exam.setGenerationMode("AUTO");
        exam.setSections(sections);
        exam.setQuestionCount(sections.stream().mapToInt(ExamSection::getCount).sum());
        exam.setTotalScore(sections.stream().mapToInt(section -> section.getCount() * section.getScorePerQuestion()).sum());

        List<PaperQuestion> paperQuestions = buildPaperQuestions(exam.getCourseId(), exam.getSections());
        Exam savedExam = examRepository.save(exam);
        replacePaperQuestions(savedExam.getId(), paperQuestions);
        return toDTO(savedExam);
    }

    public ExamDTO publishExam(String id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Exam not found"));
        if (!paperQuestionRepository.existsByPaperId(id)) {
            throw new BusinessException("Exam has no generated questions and cannot be published");
        }
        exam.setStatus("PUBLISHED");
        return toDTO(examRepository.save(exam));
    }

    public ExamDetailDTO getExamDetail(String id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Exam not found"));
        return toDetailDTO(exam, true);
    }

    @Transactional
    public void deleteExam(String id) {
        if (!examRepository.existsById(id)) {
            throw new BusinessException("Exam not found");
        }
        // 先删除该试卷的所有学生考试成绩记录
        examResultRepository.deleteByExamId(id);
        // 删除试卷题目关联
        paperQuestionRepository.deleteByPaperId(id);
        // 最后删除试卷本身
        examRepository.deleteById(id);
    }

    public long countExams() {
        return examRepository.count();
    }

    public List<StudentExamDTO> listStudentExams(Authentication authentication) {
        User user = requireStudent(authentication);
        Map<String, ExamResult> resultMap = examResultRepository.findByStudentIdOrderBySubmitTimeDesc(user.getId()).stream()
                .filter(result -> StringUtils.hasText(result.getExamId()))
                .collect(Collectors.toMap(
                        ExamResult::getExamId,
                        result -> result,
                        (left, right) -> {
                            if (left.getSubmitTime() == null) {
                                return right;
                            }
                            if (right.getSubmitTime() == null) {
                                return left;
                            }
                            return left.getSubmitTime().isAfter(right.getSubmitTime()) ? left : right;
                        }
                ));

        return examRepository.findAll().stream()
                .filter(exam -> "PUBLISHED".equals(exam.getStatus()))
                .filter(exam -> paperQuestionRepository.existsByPaperId(exam.getId()))
                .filter(exam -> user.getCourses() == null || user.getCourses().isEmpty() || user.getCourses().contains(exam.getCourseId()))
                .sorted(Comparator.comparing(
                        Exam::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .map(exam -> toStudentDTO(exam, resultMap.get(exam.getId())))
                .toList();
    }

    public ExamDetailDTO getExamForStudent(String examId, Authentication authentication) {
        User user = requireStudent(authentication);
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new BusinessException("Exam not found"));
        if (!"PUBLISHED".equals(exam.getStatus())) {
            throw new BusinessException("Current exam is not available");
        }
        if (!paperQuestionRepository.existsByPaperId(examId)) {
            throw new BusinessException("Current exam has no generated questions");
        }
        if (examResultRepository.findByExamIdAndStudentId(examId, user.getId()).isPresent()) {
            throw new BusinessException("You have already submitted this exam");
        }
        return toDetailDTO(exam, false);
    }

    @Transactional
    public ExamResult submitExam(SubmitExamRequest request, Authentication authentication) {
        User student = requireStudent(authentication);
        
        // 防重复提交检查（30秒内同一用户不能重复提交同一考试）
        String lockKey = "exam:submit:" + student.getId() + ":" + request.getExamId();
        if (!rateLimiter.tryLock(lockKey, 30)) {
            throw new BusinessException("请勿重复提交，请稍后再试");
        }

        try {
            return doSubmitExam(request, student);
        } finally {
            rateLimiter.releaseLock(lockKey);
        }
    }

    private ExamResult doSubmitExam(SubmitExamRequest request, User student) {
        Exam exam = examRepository.findById(request.getExamId())
                .orElseThrow(() -> new BusinessException("Exam not found"));
        if (!"PUBLISHED".equals(exam.getStatus())) {
            throw new BusinessException("Current exam is not open for submission");
        }
        if (!paperQuestionRepository.existsByPaperId(exam.getId())) {
            throw new BusinessException("Current exam has no generated questions");
        }
        if (examResultRepository.findByExamIdAndStudentId(exam.getId(), student.getId()).isPresent()) {
            throw new BusinessException("You have already submitted this exam");
        }

        List<PaperQuestion> paperQuestions = paperQuestionRepository.findByPaperId(request.getExamId()).stream()
                .sorted(Comparator.comparingInt(PaperQuestion::getSortOrder))
                .toList();
        if (paperQuestions.isEmpty()) {
            throw new BusinessException("Current exam has no generated questions");
        }

        Map<String, QuestionRecord> questionMap = questionAdminService.getQuestionsByIds(
                        paperQuestions.stream().map(PaperQuestion::getQuestionId).toList()
                ).stream()
                .collect(Collectors.toMap(QuestionRecord::getId, question -> question));

        double fullScore = 0;
        double objectiveScore = 0;
        double subjectiveScore = 0;
        int correctCount = 0;
        int wrongCount = 0;
        int pendingCount = 0;
        List<ExamQuestionResult> questionResults = new ArrayList<>();

        Map<String, String> answers = request.getAnswers() == null ? Map.of() : request.getAnswers();
        for (PaperQuestion paperQuestion : paperQuestions) {
            fullScore += paperQuestion.getScore();
            String questionId = paperQuestion.getQuestionId();
            String studentAnswer = answers.getOrDefault(questionId, "");
            QuestionJudgement judgement = judgeQuestion(questionMap.get(questionId), studentAnswer, paperQuestion.getScore());

            if (judgement.pending()) {
                pendingCount++;
            } else if (Boolean.TRUE.equals(judgement.correct())) {
                correctCount++;
            } else {
                wrongCount++;
            }

            if (judgement.subjective()) {
                subjectiveScore += judgement.score();
            } else {
                objectiveScore += judgement.score();
            }

            ExamQuestionResult result = new ExamQuestionResult();
            result.setQuestionId(questionId);
            result.setStudentAnswer(studentAnswer);
            result.setCorrect(judgement.correct());
            result.setScore(judgement.score());
            questionResults.add(result);
        }

        ExamResult result = new ExamResult();
        result.setExamId(exam.getId());
        result.setExamName(exam.getName());
        result.setCourseId(exam.getCourseId());
        result.setCourseName(resolveCourseName(exam.getCourseId()));
        result.setStudentId(student.getId());
        result.setStudentName(student.getRealName());
        result.setScore(objectiveScore + subjectiveScore);
        result.setFullScore(fullScore);
        result.setObjectiveScore(objectiveScore);
        result.setSubjectiveScore(subjectiveScore);
        result.setAccuracyRate(paperQuestions.isEmpty() ? 0 : (double) correctCount / paperQuestions.size());
        result.setCorrectCount(correctCount);
        result.setWrongCount(wrongCount);
        result.setPendingCount(pendingCount);
        result.setSubmitTime(LocalDateTime.now());
        result.setStatus(pendingCount > 0 ? "SUBMITTED" : "GRADED");
        result.setQuestionResults(questionResults);
        
        ExamResult saved = examResultRepository.save(result);
        rankingService.updateExamScore(student.getId(), saved.getScore());
        
        return saved;
    }

    public List<ExamResult> getExamResults(String examId) {
        return examResultRepository.findByExamId(examId);
    }

    private void applySaveRequest(Exam exam, SaveExamRequest request) {
        Course course = courseService.getCourse(request.getCourseId());
        exam.setName(request.getName().trim());
        exam.setCourseId(course.getId());
        exam.setDuration(request.getDuration());

        List<ExamSection> sections = request.getSections().stream()
                .filter(section -> section.getCount() > 0)
                .map(section -> createSection(section.getType(), section.getCount(), section.getScorePerQuestion()))
                .toList();

        exam.setSections(sections);
        exam.setQuestionCount(sections.stream().mapToInt(ExamSection::getCount).sum());
        exam.setTotalScore(sections.stream().mapToInt(section -> section.getCount() * section.getScorePerQuestion()).sum());
        if (!StringUtils.hasText(exam.getStatus())) {
            exam.setStatus("DRAFT");
        }
    }

    private void replacePaperQuestions(String examId, List<PaperQuestion> paperQuestions) {
        paperQuestionRepository.deleteByPaperId(examId);
        for (PaperQuestion paperQuestion : paperQuestions) {
            paperQuestion.setPaperId(examId);
        }
        if (!paperQuestions.isEmpty()) {
            paperQuestionRepository.saveAll(paperQuestions);
        }
    }

    private ExamSection createSection(String type, int count, int scorePerQuestion) {
        ExamSection section = new ExamSection();
        section.setType(type);
        section.setCount(Math.max(0, count));
        section.setScorePerQuestion(Math.max(1, scorePerQuestion));
        return section;
    }

    private List<ExamSectionDTO> planSections(GenerateExamRequest request) {
        Map<String, Long> availability = questionAdminService.countByCourseIdGroupedByType(request.getCourseId());
        int totalAvailable = availability.values().stream().mapToInt(Long::intValue).sum();

        if (totalAvailable <= 0) {
            throw new BusinessException("Current question bank has no available questions");
        }
        if (request.getTotalQuestions() > totalAvailable) {
            throw new BusinessException(String.format(
                    "Current question bank only has %d questions, less than the requested %d",
                    totalAvailable,
                    request.getTotalQuestions()
            ));
        }

        List<SectionPlan> candidates = new ArrayList<>();
        for (ExamSectionDTO section : request.getSections()) {
            long available = availability.getOrDefault(section.getType(), 0L);
            if (available <= 0) {
                continue;
            }
            candidates.add(new SectionPlan(
                    section.getType(),
                    Math.max(section.getCount(), 1),
                    Math.max(section.getScorePerQuestion(), 1),
                    (int) available
            ));
        }

        if (candidates.isEmpty()) {
            throw new BusinessException("Current question bank has no available section types for generation");
        }

        int targetCount = Math.max(1, request.getTotalQuestions());
        int weightSum = candidates.stream().mapToInt(SectionPlan::weight).sum();
        if (weightSum <= 0) {
            weightSum = candidates.size();
        }

        int assigned = 0;
        for (SectionPlan candidate : candidates) {
            int allocated = targetCount * candidate.weight() / weightSum;
            candidate.count = Math.min(allocated, candidate.available());
            assigned += candidate.count;
        }

        int remaining = targetCount - assigned;
        while (remaining > 0) {
            SectionPlan next = pickNextSection(candidates);
            if (next == null) {
                break;
            }
            next.count += 1;
            remaining -= 1;
        }

        if (remaining > 0) {
            throw new BusinessException(String.format(
                    "Question bank can only satisfy %d questions, still missing %d",
                    targetCount - remaining,
                    remaining
            ));
        }

        List<ExamSectionDTO> plannedSections = new ArrayList<>();
        for (SectionPlan candidate : candidates) {
            if (candidate.count <= 0) {
                continue;
            }
            ExamSectionDTO dto = new ExamSectionDTO();
            dto.setType(candidate.type());
            dto.setCount(candidate.count);
            dto.setScorePerQuestion(candidate.scorePerQuestion());
            plannedSections.add(dto);
        }
        return plannedSections;
    }

    private SectionPlan pickNextSection(List<SectionPlan> candidates) {
        SectionPlan result = null;
        for (SectionPlan candidate : candidates) {
            if (candidate.count >= candidate.available()) {
                continue;
            }
            if (result == null) {
                result = candidate;
                continue;
            }

            int currentGap = candidate.available() - candidate.count;
            int resultGap = result.available() - result.count;
            if (candidate.count < result.count || (candidate.count == result.count && currentGap > resultGap)) {
                result = candidate;
            }
        }
        return result;
    }

    private List<PaperQuestion> buildPaperQuestions(String courseId, List<ExamSection> sections) {
        List<PaperQuestion> paperQuestions = new ArrayList<>();
        int sortOrder = 1;

        for (ExamSection section : sections) {
            if (section.getCount() <= 0) {
                continue;
            }

            List<QuestionRecord> selectedQuestions = questionAdminService.getRandomQuestionsByTypeAndCourse(
                    courseId,
                    section.getType(),
                    section.getCount()
            );
            if (selectedQuestions.size() < section.getCount()) {
                long availableCount = questionAdminService.countByCourseIdAndType(courseId, section.getType());
                throw new BusinessException(String.format(
                        "%s currently has only %d questions, less than the requested %d",
                        getQuestionTypeLabel(section.getType()),
                        availableCount,
                        section.getCount()
                ));
            }

            for (QuestionRecord question : selectedQuestions) {
                PaperQuestion paperQuestion = new PaperQuestion();
                paperQuestion.setQuestionId(question.getId());
                paperQuestion.setScore(section.getScorePerQuestion());
                paperQuestion.setSortOrder(sortOrder++);
                paperQuestions.add(paperQuestion);
            }
        }

        return paperQuestions;
    }

    private QuestionJudgement judgeQuestion(QuestionRecord question, String studentAnswer, int questionScore) {
        if (question == null) {
            return new QuestionJudgement(false, 0D, false, false);
        }

        if ("SHORT_ANSWER".equals(question.getType())) {
            return judgeShortAnswer(question.getAnswer(), studentAnswer, questionScore);
        }

        if (!StringUtils.hasText(studentAnswer)) {
            return new QuestionJudgement(false, 0D, false, false);
        }

        String normalizedAnswer = normalizeAnswer(studentAnswer);
        return switch (question.getType()) {
            case "SINGLE_CHOICE", "TRUE_FALSE" -> {
                boolean correct = normalizeAnswer(question.getAnswer()).equals(normalizedAnswer);
                yield new QuestionJudgement(correct, correct ? (double) questionScore : 0D, false, false);
            }
            case "MULTIPLE_CHOICE" -> judgeMultipleChoice(question.getAnswer(), normalizedAnswer, questionScore);
            case "FILL_BLANK" -> {
                boolean correct = splitBlankAnswers(question.getAnswer()).contains(normalizeBlankAnswer(studentAnswer));
                yield new QuestionJudgement(correct, correct ? (double) questionScore : 0D, false, false);
            }
            default -> new QuestionJudgement(false, 0D, false, false);
        };
    }

    private QuestionJudgement judgeMultipleChoice(String answer, String studentAnswer, int questionScore) {
        Set<String> standard = splitAnswerSet(answer);
        Set<String> student = splitAnswerSet(studentAnswer);
        if (student.isEmpty()) {
            return new QuestionJudgement(false, 0D, false, false);
        }
        if (standard.equals(student)) {
            return new QuestionJudgement(true, (double) questionScore, false, false);
        }
        if (standard.containsAll(student)) {
            return new QuestionJudgement(false, questionScore / 2D, false, false);
        }
        return new QuestionJudgement(false, 0D, false, false);
    }

    /**
     * 简答题评分（关键词匹配算法）
     * 
     * @param standardAnswer 标准答案（支持关键词用 | 分隔，或完整句子）
     * @param studentAnswer 学生答案
     * @param questionScore 题目满分
     * @return 评分结果
     */
    private QuestionJudgement judgeShortAnswer(String standardAnswer, String studentAnswer, int questionScore) {
        // 如果学生没有作答，得0分
        if (!StringUtils.hasText(studentAnswer)) {
            return new QuestionJudgement(false, 0D, true, false);
        }

        // 提取标准答案中的关键词
        List<String> keywords = extractKeywords(standardAnswer);
        
        // 如果没有配置关键词，直接给0分（不再标记为待人工复核）
        if (keywords.isEmpty()) {
            return new QuestionJudgement(false, 0D, true, false);
        }

        // 计算匹配的关键词数量
        int matchedCount = 0;
        String normalizedStudentAnswer = normalizeText(studentAnswer);
        
        for (String keyword : keywords) {
            if (normalizedStudentAnswer.contains(normalizeText(keyword))) {
                matchedCount++;
            }
        }

        // 根据匹配率计算得分
        double matchRate = (double) matchedCount / keywords.size();
        double score = Math.round(matchRate * questionScore * 100.0) / 100.0;
        
        // 至少匹配一个关键词才给分
        boolean passed = matchedCount > 0;
        
        return new QuestionJudgement(passed, score, true, false);
    }

    /**
     * 从标准答案中提取关键词
     * 支持两种格式：
     * 1. 关键词模式：关键词之间用 | 分隔，如 "面向对象|封装|继承|多态"
     * 2. 句子模式：自动分词提取关键术语（简单实现：按空格和标点分割）
     */
    private List<String> extractKeywords(String answer) {
        if (!StringUtils.hasText(answer)) {
            return List.of();
        }

        // 如果包含 | 分隔符，说明是明确的关键词列表
        if (answer.contains("|")) {
            return List.of(answer.split("\\|")).stream()
                    .map(String::trim)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.toList());
        }

        // 否则，尝试从句子中提取关键词
        // 简单策略：按中文标点和空格分割，过滤掉常见停用词
        return extractKeywordsFromSentence(answer);
    }

    /**
     * 从句子中提取关键词（简单分词实现）
     */
    private List<String> extractKeywordsFromSentence(String sentence) {
        // 定义常见中文停用词
        Set<String> stopWords = Set.of(
                "的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都", "一", "一个",
                "上", "也", "很", "到", "说", "要", "去", "你", "会", "着", "没有", "看", "好",
                "自己", "这", "他", "她", "它", "们", "那", "些", "什么", "怎么", "如何", "可以"
        );

        // 按中文标点和空格分割
        String[] words = sentence.split("[，。！？、；：\"'（）《》【】\\s]+");
        
        return List.of(words).stream()
                .map(String::trim)
                .filter(w -> w.length() >= 2)  // 过滤掉单字
                .filter(w -> !stopWords.contains(w))  // 过滤停用词
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 标准化文本（去除空格、转小写等）
     */
    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        return text.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private Set<String> splitAnswerSet(String answer) {
        return List.of(normalizeAnswer(answer).split(",")).stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
    }

    private Set<String> splitBlankAnswers(String answer) {
        return List.of((answer == null ? "" : answer).split("\\|")).stream()
                .map(this::normalizeBlankAnswer)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
    }

    private String normalizeAnswer(String answer) {
        if (!StringUtils.hasText(answer)) {
            return "";
        }
        return List.of(answer.toUpperCase(Locale.ROOT).replace('，', ',').split(",")).stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .sorted()
                .collect(Collectors.joining(","));
    }

    private String normalizeBlankAnswer(String answer) {
        return normalizeAnswer(answer).replaceAll("\\s+", "");
    }

    private String getQuestionTypeLabel(String type) {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("SINGLE_CHOICE", "Single Choice");
        labels.put("MULTIPLE_CHOICE", "Multiple Choice");
        labels.put("TRUE_FALSE", "True / False");
        labels.put("FILL_BLANK", "Fill Blank");
        labels.put("SHORT_ANSWER", "Short Answer");
        return labels.getOrDefault(type, type);
    }

    public ExamDetailDTO toDetailDTO(Exam exam, boolean includeAnswer) {
        List<PaperQuestion> paperQuestions = paperQuestionRepository.findByPaperId(exam.getId()).stream()
                .sorted(Comparator.comparingInt(PaperQuestion::getSortOrder))
                .toList();

        List<String> questionIds = paperQuestions.stream()
                .map(PaperQuestion::getQuestionId)
                .toList();

        Map<String, QuestionRecord> questionMap = new HashMap<>();
        for (QuestionRecord question : questionAdminService.getQuestionsByIds(questionIds)) {
            questionMap.put(question.getId(), question);
        }

        ExamDetailDTO dto = new ExamDetailDTO();
        dto.setId(exam.getId());
        dto.setName(exam.getName());
        dto.setCourseId(exam.getCourseId());
        dto.setCourseName(resolveCourseName(exam.getCourseId()));
        dto.setDuration(exam.getDuration());
        dto.setQuestionCount(exam.getQuestionCount());
        dto.setTotalScore(exam.getTotalScore());
        dto.setStatus(exam.getStatus());
        dto.setGenerationMode(exam.getGenerationMode());
        dto.setSections(exam.getSections().stream().map(section -> {
            ExamSectionDTO sectionDTO = new ExamSectionDTO();
            sectionDTO.setType(section.getType());
            sectionDTO.setCount(section.getCount());
            sectionDTO.setScorePerQuestion(section.getScorePerQuestion());
            return sectionDTO;
        }).toList());
        dto.setQuestions(paperQuestions.stream()
                .map(paperQuestion -> toQuestionDetailDTO(
                        paperQuestion,
                        questionMap.get(paperQuestion.getQuestionId()),
                        includeAnswer
                ))
                .toList());
        return dto;
    }

    private ExamQuestionDetailDTO toQuestionDetailDTO(PaperQuestion paperQuestion, QuestionRecord question, boolean includeAnswer) {
        ExamQuestionDetailDTO dto = new ExamQuestionDetailDTO();
        dto.setQuestionId(paperQuestion.getQuestionId());
        dto.setSortOrder(paperQuestion.getSortOrder());
        dto.setScore(paperQuestion.getScore());
        if (question == null) {
            dto.setType("UNKNOWN");
            dto.setDifficulty("MEDIUM");
            dto.setContent("This question is missing from the question bank");
            dto.setOptions(List.of());
            dto.setTags(List.of("missing-question"));
            return dto;
        }

        dto.setType(question.getType());
        dto.setDifficulty(question.getDifficulty());
        dto.setContent(question.getContent());
        dto.setOptions((question.getOptions() == null ? List.<QuestionOptionRecord>of() : question.getOptions())
                .stream()
                .map(option -> {
                    ExamQuestionOptionDTO optionDTO = new ExamQuestionOptionDTO();
                    optionDTO.setKey(option.getKey());
                    optionDTO.setContent(option.getContent());
                    return optionDTO;
                })
                .toList());
        dto.setTags(question.getTags() == null ? List.of() : question.getTags());
        if (includeAnswer) {
            dto.setAnswer(question.getAnswer());
            dto.setAnswerAnalysis(question.getAnswerAnalysis());
        }
        return dto;
    }

    private String resolveCourseName(String courseId) {
        try {
            return courseService.getCourse(courseId).getName();
        } catch (BusinessException ex) {
            return courseId;
        }
    }

    private User requireStudent(Authentication authentication) {
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (principal instanceof User user) {
            return userService.getById(user.getId());
        }
        throw new BusinessException("Current user authentication is invalid");
    }

    private StudentExamDTO toStudentDTO(Exam exam, ExamResult result) {
        StudentExamDTO dto = new StudentExamDTO();
        dto.setId(exam.getId());
        dto.setName(exam.getName());
        dto.setCourseId(exam.getCourseId());
        dto.setCourseName(resolveCourseName(exam.getCourseId()));
        dto.setDuration(exam.getDuration());
        dto.setQuestionCount(exam.getQuestionCount());
        dto.setTotalScore(exam.getTotalScore());
        dto.setStatus(exam.getStatus());
        dto.setSections(exam.getSections().stream().map(section -> {
            ExamSectionDTO sectionDTO = new ExamSectionDTO();
            sectionDTO.setType(section.getType());
            sectionDTO.setCount(section.getCount());
            sectionDTO.setScorePerQuestion(section.getScorePerQuestion());
            return sectionDTO;
        }).toList());
        if (result != null) {
            dto.setSubmitted(true);
            dto.setResultId(result.getId());
            dto.setScore(result.getScore());
            dto.setResultStatus(result.getStatus());
            dto.setSubmittedAt(result.getSubmitTime());
        }
        return dto;
    }

    private ExamDTO toDTO(Exam exam) {
        ExamDTO dto = new ExamDTO();
        dto.setId(exam.getId());
        dto.setName(exam.getName());
        dto.setCourseId(exam.getCourseId());
        dto.setCourseName(resolveCourseName(exam.getCourseId()));
        dto.setDuration(exam.getDuration());
        dto.setQuestionCount(exam.getQuestionCount());
        dto.setTotalScore(exam.getTotalScore());
        dto.setStatus(exam.getStatus());
        dto.setSections(exam.getSections().stream().map(section -> {
            ExamSectionDTO sectionDTO = new ExamSectionDTO();
            sectionDTO.setType(section.getType());
            sectionDTO.setCount(section.getCount());
            sectionDTO.setScorePerQuestion(section.getScorePerQuestion());
            return sectionDTO;
        }).toList());
        return dto;
    }

    private record QuestionJudgement(Boolean correct, Double score, boolean subjective, boolean pending) {
    }

    private static final class SectionPlan {
        private final String type;
        private final int weight;
        private final int scorePerQuestion;
        private final int available;
        private int count;

        private SectionPlan(String type, int weight, int scorePerQuestion, int available) {
            this.type = type;
            this.weight = weight;
            this.scorePerQuestion = scorePerQuestion;
            this.available = available;
        }

        private String type() {
            return type;
        }

        private int weight() {
            return weight;
        }

        private int scorePerQuestion() {
            return scorePerQuestion;
        }

        private int available() {
            return available;
        }
    }
}
