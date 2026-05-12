package com.quiz.exam.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class GenerateExamRequest {
    @NotBlank(message = "试卷名称不能为空")
    private String name;

    @NotBlank(message = "题库分类不能为空")
    private String courseId;

    @Min(value = 1, message = "题目总数必须大于0")
    private int totalQuestions;

    @Min(value = 1, message = "总分必须大于0")
    private int totalScore;

    @Min(value = 1, message = "考试时长必须大于0")
    private int duration;

    @NotEmpty(message = "题型分布不能为空")
    private List<ExamSectionDTO> sections;

    private int difficultyRatio;
}
