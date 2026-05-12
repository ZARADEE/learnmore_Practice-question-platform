package com.quiz.analytics.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 考试整体分析报告DTO（管理员视角）
 */
@Data
public class ExamAnalysisDTO {
    private String examId;
    private String examName;
    private String courseName;
    
    // 基本统计
    private Integer totalStudents;      // 参加学生总数
    private Integer submittedCount;     // 已提交人数
    private Integer gradedCount;        // 已批改人数
    
    // 分数统计
    private Double averageScore;        // 平均分
    private Double highestScore;        // 最高分
    private Double lowestScore;         // 最低分
    private Double passRate;            // 及格率（>=60分）
    
    // 分数分布
    private Map<String, Integer> scoreDistribution;  // 分数段分布 {"90-100": 5, "80-89": 10, ...}
    
    // 题目分析
    private List<QuestionAnalysisDTO> questionAnalyses;  // 每道题的分析
    
    // 知识点分析
    private Map<String, KnowledgePointStatsDTO> knowledgePointStats;  // 知识点掌握情况
}
