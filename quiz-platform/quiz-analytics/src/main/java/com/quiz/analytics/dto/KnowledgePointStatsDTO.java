package com.quiz.analytics.dto;

import lombok.Data;

/**
 * 知识点掌握情况DTO
 */
@Data
public class KnowledgePointStatsDTO {
    private String knowledgePoint;      // 知识点名称
    private Integer questionCount;      // 相关题目数
    private Integer attemptedCount;     // 尝试次数
    private Integer correctCount;       // 答对次数
    private Double masteryRate;         // 掌握率（正确率）
    private String masteryLevel;        // 掌握程度：优秀/良好/待加强/薄弱
}
