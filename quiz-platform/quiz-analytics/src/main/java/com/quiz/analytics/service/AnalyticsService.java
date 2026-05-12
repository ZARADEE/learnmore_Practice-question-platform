package com.quiz.analytics.service;

import com.quiz.analytics.dto.*;
import com.quiz.common.cache.RankingService;
import com.quiz.analytics.entity.ScoreQuestionResult;
import com.quiz.analytics.entity.ScoreRecord;
import com.quiz.analytics.repository.ScoreRecordRepository;
import com.quiz.common.exception.BusinessException;
import com.quiz.exam.dto.ExamDetailDTO;
import com.quiz.exam.dto.ExamQuestionDetailDTO;
import com.quiz.exam.entity.ExamQuestionResult;
import com.quiz.exam.entity.ExamResult;
import com.quiz.exam.repository.ExamResultRepository;
import com.quiz.exam.service.ExamService;
import com.quiz.user.entity.User;
import com.quiz.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final ScoreRecordRepository scoreRecordRepository;
    private final ExamResultRepository examResultRepository;
    private final ExamService examService;
    private final UserService userService;
    private final RankingService rankingService;

    public List<ScoreRecordDTO> listMyScores(User user) {
        List<ScoreRecordDTO> examResults = examResultRepository.findByStudentIdOrderBySubmitTimeDesc(user.getId()).stream()
                .map(this::toScoreRecordDTO)
                .toList();
        if (!examResults.isEmpty()) {
            return examResults;
        }
        return scoreRecordRepository.findByUserIdOrderBySubmittedAtDesc(user.getId()).stream()
                .map(this::toLegacyScoreRecordDTO)
                .toList();
    }

    public ExamDetailDTO getScoreReview(String scoreRecordId, User user) {
        var examResult = examResultRepository.findByIdAndStudentId(scoreRecordId, user.getId());
        if (examResult.isPresent()) {
            return mergeExamReview(examResult.get());
        }

        ScoreRecord record = scoreRecordRepository.findByIdAndUserId(scoreRecordId, user.getId())
                .orElseThrow(() -> new BusinessException("Score record not found"));
        if (!"GRADED".equals(record.getStatus())) {
            throw new BusinessException("Current exam has not been graded yet");
        }
        if (!StringUtils.hasText(record.getExamId())) {
            throw new BusinessException("Current score has no review data");
        }

        ExamDetailDTO detail = examService.getExamDetail(record.getExamId());
        Map<String, ScoreQuestionResult> resultMap = new LinkedHashMap<>();
        for (ScoreQuestionResult questionResult : record.getQuestionResults()) {
            if (questionResult.getQuestionId() != null) {
                resultMap.put(questionResult.getQuestionId(), questionResult);
            }
        }

        for (ExamQuestionDetailDTO question : detail.getQuestions()) {
            ScoreQuestionResult questionResult = resultMap.get(question.getQuestionId());
            if (questionResult == null) {
                continue;
            }
            question.setStudentAnswer(questionResult.getStudentAnswer());
            question.setCorrect(questionResult.getCorrect());
            question.setAwardedScore(questionResult.getScore() == null ? null : questionResult.getScore().doubleValue());
        }
        return detail;
    }

    private ExamDetailDTO mergeExamReview(ExamResult record) {
        if (!"GRADED".equals(record.getStatus())) {
            throw new BusinessException("Current exam has not been graded yet");
        }
        if (!StringUtils.hasText(record.getExamId())) {
            throw new BusinessException("Current score has no review data");
        }

        ExamDetailDTO detail = examService.getExamDetail(record.getExamId());
        Map<String, ExamQuestionResult> resultMap = new LinkedHashMap<>();
        for (ExamQuestionResult questionResult : record.getQuestionResults()) {
            if (questionResult.getQuestionId() != null) {
                resultMap.put(questionResult.getQuestionId(), questionResult);
            }
        }

        for (ExamQuestionDetailDTO question : detail.getQuestions()) {
            ExamQuestionResult questionResult = resultMap.get(question.getQuestionId());
            if (questionResult == null) {
                continue;
            }
            question.setStudentAnswer(questionResult.getStudentAnswer());
            question.setCorrect(questionResult.getCorrect());
            question.setAwardedScore(questionResult.getScore());
        }
        return detail;
    }

    private ScoreRecordDTO toScoreRecordDTO(ExamResult record) {
        ScoreRecordDTO dto = new ScoreRecordDTO();
        dto.setId(record.getId());
        dto.setExamId(record.getExamId());
        dto.setExamName(record.getExamName());
        dto.setCourseName(record.getCourseName());
        dto.setTotalScore(record.getScore());
        dto.setFullScore(record.getFullScore());
        dto.setObjectiveScore(record.getObjectiveScore());
        dto.setSubjectiveScore(record.getSubjectiveScore());
        dto.setAccuracyRate(record.getAccuracyRate());
        dto.setStatus(record.getStatus());
        dto.setReviewAvailable("GRADED".equals(record.getStatus()) && StringUtils.hasText(record.getExamId()));
        dto.setSubmittedAt(record.getSubmitTime());
        return dto;
    }

    private ScoreRecordDTO toLegacyScoreRecordDTO(ScoreRecord record) {
        ScoreRecordDTO dto = new ScoreRecordDTO();
        dto.setId(record.getId());
        dto.setExamId(record.getExamId());
        dto.setExamName(record.getExamName());
        dto.setCourseName(record.getCourseName());
        dto.setTotalScore(record.getTotalScore() == null ? null : record.getTotalScore().doubleValue());
        dto.setFullScore(record.getFullScore() == null ? null : record.getFullScore().doubleValue());
        dto.setObjectiveScore(record.getObjectiveScore() == null ? null : record.getObjectiveScore().doubleValue());
        dto.setSubjectiveScore(record.getSubjectiveScore() == null ? null : record.getSubjectiveScore().doubleValue());
        dto.setAccuracyRate(record.getAccuracyRate());
        dto.setStatus(record.getStatus());
        dto.setReviewAvailable("GRADED".equals(record.getStatus()) && StringUtils.hasText(record.getExamId()));
        dto.setSubmittedAt(record.getSubmittedAt());
        return dto;
    }

    /**
     * 获取考试整体分析报告（管理员）
     */
    public ExamAnalysisDTO getExamAnalysis(String examId) {
        List<ExamResult> results = examResultRepository.findByExamId(examId);
        if (results.isEmpty()) {
            throw new BusinessException("No exam results found for this exam");
        }

        ExamDetailDTO examDetail = examService.getExamDetail(examId);
        ExamAnalysisDTO analysis = new ExamAnalysisDTO();
        analysis.setExamId(examId);
        analysis.setExamName(examDetail.getName());
        analysis.setCourseName(examDetail.getCourseName());

        // 基本统计
        int totalStudents = results.size();
        int submittedCount = (int) results.stream().filter(r -> "SUBMITTED".equals(r.getStatus()) || "GRADED".equals(r.getStatus())).count();
        int gradedCount = (int) results.stream().filter(r -> "GRADED".equals(r.getStatus())).count();
        
        analysis.setTotalStudents(totalStudents);
        analysis.setSubmittedCount(submittedCount);
        analysis.setGradedCount(gradedCount);

        // 只统计已批改的成绩
        List<ExamResult> gradedResults = results.stream()
                .filter(r -> "GRADED".equals(r.getStatus()))
                .toList();

        if (!gradedResults.isEmpty()) {
            // 分数统计
            double avgScore = gradedResults.stream().mapToDouble(ExamResult::getScore).average().orElse(0.0);
            double maxScore = gradedResults.stream().mapToDouble(ExamResult::getScore).max().orElse(0.0);
            double minScore = gradedResults.stream().mapToDouble(ExamResult::getScore).min().orElse(0.0);
            long passCount = gradedResults.stream().filter(r -> r.getScore() >= 60).count();
            double passRate = (double) passCount / gradedResults.size() * 100;

            analysis.setAverageScore(Math.round(avgScore * 100.0) / 100.0);
            analysis.setHighestScore(maxScore);
            analysis.setLowestScore(minScore);
            analysis.setPassRate(Math.round(passRate * 100.0) / 100.0);

            // 分数分布
            Map<String, Integer> scoreDistribution = calculateScoreDistribution(gradedResults);
            analysis.setScoreDistribution(scoreDistribution);
        }

        // 题目分析
        List<QuestionAnalysisDTO> questionAnalyses = analyzeQuestions(examDetail, gradedResults);
        analysis.setQuestionAnalyses(questionAnalyses);

        // 知识点分析
        Map<String, KnowledgePointStatsDTO> knowledgeStats = analyzeKnowledgePoints(examDetail, gradedResults);
        analysis.setKnowledgePointStats(knowledgeStats);

        return analysis;
    }

    /**
     * 获取学生个人成绩报告
     */
    public StudentReportDTO getStudentReport(User user) {
        List<ExamResult> results = examResultRepository.findByStudentIdOrderBySubmitTimeDesc(user.getId());
        
        StudentReportDTO report = new StudentReportDTO();
        report.setStudentId(user.getId());
        report.setStudentName(user.getRealName());

        if (results.isEmpty()) {
            report.setTotalExams(0);
            report.setAverageScore(0.0);
            report.setHighestScore(0.0);
            report.setLowestScore(0.0);
            report.setPassRate(0.0);
            report.setScoreTrends(new ArrayList<>());
            report.setKnowledgePoints(new HashMap<>());
            report.setWeakKnowledgePoints(new ArrayList<>());
            report.setStrongKnowledgePoints(new ArrayList<>());
            return report;
        }

        // 总体统计
        List<ExamResult> gradedResults = results.stream()
                .filter(r -> "GRADED".equals(r.getStatus()))
                .toList();

        report.setTotalExams(results.size());
        
        if (!gradedResults.isEmpty()) {
            double avgScore = gradedResults.stream().mapToDouble(ExamResult::getScore).average().orElse(0.0);
            double maxScore = gradedResults.stream().mapToDouble(ExamResult::getScore).max().orElse(0.0);
            double minScore = gradedResults.stream().mapToDouble(ExamResult::getScore).min().orElse(0.0);
            long passCount = gradedResults.stream().filter(r -> r.getScore() >= 60).count();
            double passRate = (double) passCount / gradedResults.size() * 100;

            report.setAverageScore(Math.round(avgScore * 100.0) / 100.0);
            report.setHighestScore(maxScore);
            report.setLowestScore(minScore);
            report.setPassRate(Math.round(passRate * 100.0) / 100.0);
        }

        // 分数趋势（最近10次）
        List<ScoreTrendDTO> trends = results.stream()
                .limit(10)
                .map(this::toScoreTrendDTO)
                .collect(Collectors.toList());
        Collections.reverse(trends);  // 时间从早到晚
        report.setScoreTrends(trends);

        // 知识点掌握情况
        Map<String, KnowledgePointStatsDTO> knowledgeStats = analyzeStudentKnowledgePoints(user.getId(), results);
        report.setKnowledgePoints(knowledgeStats);

        // 薄弱和优势知识点
        List<String> weakPoints = new ArrayList<>();
        List<String> strongPoints = new ArrayList<>();
        knowledgeStats.forEach((kp, stats) -> {
            if (stats.getMasteryRate() < 60) {
                weakPoints.add(kp);
            } else if (stats.getMasteryRate() >= 85) {
                strongPoints.add(kp);
            }
        });
        report.setWeakKnowledgePoints(weakPoints);
        report.setStrongKnowledgePoints(strongPoints);

        return report;
    }

    public RankingBoardDTO getPracticeRankingBoard(User user, int limit) {
        return buildRankingBoard(
                "practice",
                rankingService.getPracticeRanking(limit),
                rankingService.getPracticeRankingPosition(user.getId()),
                rankingService.getPracticeScore(user.getId()),
                user.getId()
        );
    }

    public RankingBoardDTO getExamRankingBoard(User user, int limit) {
        return buildRankingBoard(
                "exam",
                rankingService.getExamRanking(limit),
                rankingService.getExamRankingPosition(user.getId()),
                rankingService.getExamScore(user.getId()),
                user.getId()
        );
    }

    /**
     * 计算分数分布
     */
    private Map<String, Integer> calculateScoreDistribution(List<ExamResult> results) {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        distribution.put("90-100", 0);
        distribution.put("80-89", 0);
        distribution.put("70-79", 0);
        distribution.put("60-69", 0);
        distribution.put("0-59", 0);

        for (ExamResult result : results) {
            double score = result.getScore();
            if (score >= 90) {
                distribution.put("90-100", distribution.get("90-100") + 1);
            } else if (score >= 80) {
                distribution.put("80-89", distribution.get("80-89") + 1);
            } else if (score >= 70) {
                distribution.put("70-79", distribution.get("70-79") + 1);
            } else if (score >= 60) {
                distribution.put("60-69", distribution.get("60-69") + 1);
            } else {
                distribution.put("0-59", distribution.get("0-59") + 1);
            }
        }

        return distribution;
    }

    /**
     * 分析题目表现
     */
    private List<QuestionAnalysisDTO> analyzeQuestions(ExamDetailDTO examDetail, List<ExamResult> results) {
        Map<String, QuestionAnalysisDTO> questionStats = new LinkedHashMap<>();

        // 初始化题目统计
        for (ExamQuestionDetailDTO q : examDetail.getQuestions()) {
            QuestionAnalysisDTO stats = new QuestionAnalysisDTO();
            stats.setQuestionId(q.getQuestionId());
            stats.setContent(q.getContent().length() > 50 ? q.getContent().substring(0, 50) + "..." : q.getContent());
            stats.setType(q.getType());
            // 将 String 类型的 difficulty 转换为 Integer（EASY=1, MEDIUM=2, HARD=3）
            String diffStr = q.getDifficulty();
            Integer difficulty = switch (diffStr) {
                case "EASY" -> 1;
                case "MEDIUM" -> 2;
                case "HARD" -> 3;
                default -> 2;
            };
            stats.setDifficulty(difficulty);
            stats.setScore((double) q.getScore());
            stats.setAnsweredCount(0);
            stats.setCorrectCount(0);
            questionStats.put(q.getQuestionId(), stats);
        }

        // 统计答题情况
        for (ExamResult result : results) {
            for (ExamQuestionResult qr : result.getQuestionResults()) {
                QuestionAnalysisDTO stats = questionStats.get(qr.getQuestionId());
                if (stats != null) {
                    stats.setAnsweredCount(stats.getAnsweredCount() + 1);
                    if (Boolean.TRUE.equals(qr.getCorrect())) {
                        stats.setCorrectCount(stats.getCorrectCount() + 1);
                    }
                }
            }
        }

        // 计算正确率和区分度
        List<QuestionAnalysisDTO> analyses = new ArrayList<>();
        for (QuestionAnalysisDTO stats : questionStats.values()) {
            if (stats.getAnsweredCount() > 0) {
                double correctRate = (double) stats.getCorrectCount() / stats.getAnsweredCount() * 100;
                stats.setCorrectRate(Math.round(correctRate * 100.0) / 100.0);
                stats.setAverageScore(Math.round(correctRate / 100.0 * stats.getScore() * 100.0) / 100.0);
                stats.setDiscrimination(evaluateDiscrimination(correctRate));
            }
            analyses.add(stats);
        }

        return analyses;
    }

    /**
     * 评估区分度
     */
    private String evaluateDiscrimination(double correctRate) {
        if (correctRate >= 70 && correctRate <= 90) {
            return "优秀";
        } else if (correctRate >= 50 && correctRate < 70) {
            return "良好";
        } else if (correctRate >= 30 && correctRate < 50) {
            return "一般";
        } else {
            return "较差";
        }
    }

    /**
     * 分析考试知识点掌握情况
     */
    private Map<String, KnowledgePointStatsDTO> analyzeKnowledgePoints(ExamDetailDTO examDetail, List<ExamResult> results) {
        Map<String, KnowledgePointStatsDTO> kpStats = new HashMap<>();

        for (ExamQuestionDetailDTO q : examDetail.getQuestions()) {
            if (q.getTags() == null) {
                continue;
            }
            for (String kp : q.getTags()) {
                KnowledgePointStatsDTO stats = kpStats.computeIfAbsent(kp, key -> {
                    KnowledgePointStatsDTO dto = new KnowledgePointStatsDTO();
                    dto.setKnowledgePoint(key);
                    dto.setQuestionCount(0);
                    dto.setAttemptedCount(0);
                    dto.setCorrectCount(0);
                    return dto;
                });
                stats.setQuestionCount(stats.getQuestionCount() + 1);
            }
        }

        // 统计每个知识点的答题情况
        for (ExamResult result : results) {
            for (ExamQuestionResult qr : result.getQuestionResults()) {
                // 查找该题的知识点
                ExamQuestionDetailDTO question = examDetail.getQuestions().stream()
                        .filter(q -> q.getQuestionId().equals(qr.getQuestionId()))
                        .findFirst()
                        .orElse(null);
                
                if (question != null && question.getTags() != null) {
                    for (String kp : question.getTags()) {
                        KnowledgePointStatsDTO stats = kpStats.get(kp);
                        if (stats != null) {
                            stats.setAttemptedCount(stats.getAttemptedCount() + 1);
                            if (Boolean.TRUE.equals(qr.getCorrect())) {
                                stats.setCorrectCount(stats.getCorrectCount() + 1);
                            }
                        }
                    }
                }
            }
        }

        // 计算掌握率
        kpStats.values().forEach(stats -> {
            if (stats.getAttemptedCount() > 0) {
                double masteryRate = (double) stats.getCorrectCount() / stats.getAttemptedCount() * 100;
                stats.setMasteryRate(Math.round(masteryRate * 100.0) / 100.0);
                stats.setMasteryLevel(evaluateMasteryLevel(masteryRate));
            } else {
                stats.setMasteryRate(0.0);
                stats.setMasteryLevel("未测试");
            }
        });

        return kpStats;
    }

    /**
     * 分析学生知识点掌握情况
     */
    private Map<String, KnowledgePointStatsDTO> analyzeStudentKnowledgePoints(String studentId, List<ExamResult> results) {
        Map<String, KnowledgePointStatsDTO> kpStats = new HashMap<>();
        Map<String, Set<String>> knowledgePointQuestions = new HashMap<>();

        for (ExamResult result : results) {
            if (!"GRADED".equals(result.getStatus())) {
                continue;
            }

            ExamDetailDTO examDetail = examService.getExamDetail(result.getExamId());
            
            for (ExamQuestionResult qr : result.getQuestionResults()) {
                ExamQuestionDetailDTO question = examDetail.getQuestions().stream()
                        .filter(q -> q.getQuestionId().equals(qr.getQuestionId()))
                        .findFirst()
                        .orElse(null);
                
                if (question != null && question.getTags() != null) {
                    for (String kp : question.getTags()) {
                        KnowledgePointStatsDTO stats = kpStats.computeIfAbsent(kp, k -> {
                            KnowledgePointStatsDTO s = new KnowledgePointStatsDTO();
                            s.setKnowledgePoint(k);
                            s.setQuestionCount(0);
                            s.setAttemptedCount(0);
                            s.setCorrectCount(0);
                            return s;
                        });

                        knowledgePointQuestions
                                .computeIfAbsent(kp, key -> new HashSet<>())
                                .add(question.getQuestionId());
                        
                        stats.setAttemptedCount(stats.getAttemptedCount() + 1);
                        if (Boolean.TRUE.equals(qr.getCorrect())) {
                            stats.setCorrectCount(stats.getCorrectCount() + 1);
                        }
                    }
                }
            }
        }

        // 计算掌握率
        kpStats.values().forEach(stats -> {
            stats.setQuestionCount(knowledgePointQuestions.getOrDefault(stats.getKnowledgePoint(), Collections.emptySet()).size());
            if (stats.getAttemptedCount() > 0) {
                double masteryRate = (double) stats.getCorrectCount() / stats.getAttemptedCount() * 100;
                stats.setMasteryRate(Math.round(masteryRate * 100.0) / 100.0);
                stats.setMasteryLevel(evaluateMasteryLevel(masteryRate));
            } else {
                stats.setMasteryRate(0.0);
                stats.setMasteryLevel("未测试");
            }
        });

        return kpStats;
    }

    /**
     * 评估掌握程度
     */
    private String evaluateMasteryLevel(double masteryRate) {
        if (masteryRate >= 85) {
            return "优秀";
        } else if (masteryRate >= 70) {
            return "良好";
        } else if (masteryRate >= 60) {
            return "待加强";
        } else {
            return "薄弱";
        }
    }

    /**
     * 转换为分数趋势DTO
     */
    private ScoreTrendDTO toScoreTrendDTO(ExamResult result) {
        ScoreTrendDTO dto = new ScoreTrendDTO();
        dto.setExamId(result.getExamId());
        dto.setExamName(result.getExamName());
        dto.setScore(result.getScore());
        dto.setFullScore(result.getFullScore());
        dto.setSubmittedAt(result.getSubmitTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        return dto;
    }

    private RankingBoardDTO buildRankingBoard(
            String type,
            Set<ZSetOperations.TypedTuple<Object>> rankingTuples,
            Long currentUserRank,
            Double currentUserScore,
            String currentUserId
    ) {
        RankingBoardDTO board = new RankingBoardDTO();
        board.setType(type);
        board.setCurrentUserRank(currentUserRank);
        board.setCurrentUserScore(roundScore(currentUserScore));

        List<RankingEntryDTO> entries = new ArrayList<>();
        long rank = 1;
        for (ZSetOperations.TypedTuple<Object> tuple : rankingTuples) {
            if (tuple == null || tuple.getValue() == null) {
                continue;
            }

            String userId = String.valueOf(tuple.getValue());
            User rankingUser = findUserSafely(userId);

            RankingEntryDTO entry = new RankingEntryDTO();
            entry.setRank(rank++);
            entry.setUserId(userId);
            entry.setUsername(rankingUser == null ? userId : rankingUser.getUsername());
            entry.setRealName(rankingUser == null ? "未命名用户" : rankingUser.getRealName());
            entry.setScore(roundScore(tuple.getScore()));
            entry.setHighlighted(userId.equals(currentUserId));
            entries.add(entry);
        }

        board.setEntries(entries);
        return board;
    }

    private User findUserSafely(String userId) {
        try {
            return userService.getById(userId);
        } catch (Exception ex) {
            return null;
        }
    }

    private Double roundScore(Double score) {
        if (score == null) {
            return null;
        }
        return Math.round(score * 100.0) / 100.0;
    }
}
