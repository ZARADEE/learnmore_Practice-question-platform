package com.quiz.analytics.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 学生个人成绩报告DTO
 */
@Data
public class StudentReportDTO {
    private String studentId;
    private String studentName;
    
    // 总体统计
    private Integer totalExams;         // 参加总考试数
    private Double averageScore;        // 平均分
    private Double highestScore;        // 最高分
    private Double lowestScore;         // 最低分
    private Double passRate;            // 及格率
    
    // 趋势分析
    private List<ScoreTrendDTO> scoreTrends;  // 分数趋势（最近10次）
    
    // 知识点掌握情况
    private Map<String, KnowledgePointStatsDTO> knowledgePoints;  // 各知识点掌握情况
    
    // 薄弱知识点（正确率<60%）
    private List<String> weakKnowledgePoints;
    
    // 优势知识点（正确率>=85%）
    private List<String> strongKnowledgePoints;
}
