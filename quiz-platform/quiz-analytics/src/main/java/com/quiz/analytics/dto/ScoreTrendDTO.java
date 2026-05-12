package com.quiz.analytics.dto;

import lombok.Data;

/**
 * 分数趋势DTO
 */
@Data
public class ScoreTrendDTO {
    private String examId;
    private String examName;
    private Double score;
    private Double fullScore;
    private String submittedAt;  // 提交时间
}
