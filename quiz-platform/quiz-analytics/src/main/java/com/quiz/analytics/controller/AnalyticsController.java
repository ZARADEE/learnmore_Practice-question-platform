package com.quiz.analytics.controller;

import com.quiz.analytics.dto.*;
import com.quiz.analytics.service.AnalyticsService;
import com.quiz.exam.dto.ExamDetailDTO;
import com.quiz.common.response.R;
import com.quiz.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    /**
     * 学生：获取我的成绩列表
     */
    @GetMapping("/my-scores")
    @PreAuthorize("hasRole('STUDENT')")
    public R<List<ScoreRecordDTO>> listMyScores(Authentication authentication) {
        return R.ok(analyticsService.listMyScores((User) authentication.getPrincipal()));
    }

    /**
     * 学生：获取试卷回顾详情
     */
    @GetMapping("/my-scores/{scoreRecordId}/review")
    @PreAuthorize("hasRole('STUDENT')")
    public R<ExamDetailDTO> getScoreReview(@PathVariable String scoreRecordId,
                                           Authentication authentication) {
        return R.ok(analyticsService.getScoreReview(scoreRecordId, (User) authentication.getPrincipal()));
    }

    /**
     * 管理员：获取考试整体分析报告
     */
    @GetMapping("/exam/{examId}/analysis")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamAnalysisDTO> getExamAnalysis(@PathVariable String examId) {
        return R.ok(analyticsService.getExamAnalysis(examId));
    }

    /**
     * 学生：获取个人成绩报告
     */
    @GetMapping("/student/report")
    @PreAuthorize("hasRole('STUDENT')")
    public R<StudentReportDTO> getStudentReport(Authentication authentication) {
        return R.ok(analyticsService.getStudentReport((User) authentication.getPrincipal()));
    }

    /**
     * 通用：获取刷题积分榜
     */
    @GetMapping("/rankings/practice")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public R<RankingBoardDTO> getPracticeRanking(Authentication authentication,
                                                 @RequestParam(defaultValue = "5") int limit) {
        return R.ok(analyticsService.getPracticeRankingBoard(
                (User) authentication.getPrincipal(),
                normalizeLimit(limit)
        ));
    }

    /**
     * 通用：获取考试成绩榜
     */
    @GetMapping("/rankings/exam")
    @PreAuthorize("hasAnyRole('ADMIN', 'STUDENT')")
    public R<RankingBoardDTO> getExamRanking(Authentication authentication,
                                             @RequestParam(defaultValue = "5") int limit) {
        return R.ok(analyticsService.getExamRankingBoard(
                (User) authentication.getPrincipal(),
                normalizeLimit(limit)
        ));
    }

    private int normalizeLimit(int limit) {
        return Math.max(1, Math.min(limit, 20));
    }
}
