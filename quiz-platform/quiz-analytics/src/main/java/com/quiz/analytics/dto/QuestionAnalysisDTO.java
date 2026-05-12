package com.quiz.analytics.dto;

import lombok.Data;

/**
 * 单道题目分析DTO
 */
@Data
public class QuestionAnalysisDTO {
    private String questionId;
    private String content;             // 题目内容（截取前50字符）
    private String type;                // 题型
    private Integer difficulty;         // 难度等级
    private Double score;               // 分值
    
    // 答题统计
    private Integer answeredCount;      // 答题人数
    private Integer correctCount;       // 答对人数
    private Double correctRate;         // 正确率
    private Double averageScore;        // 平均得分
    
    // 区分度指标
    private String discrimination;      // 区分度评价：优秀/良好/一般/较差
}
