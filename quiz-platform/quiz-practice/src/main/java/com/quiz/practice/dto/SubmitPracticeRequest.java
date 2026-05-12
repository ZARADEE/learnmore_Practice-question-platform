package com.quiz.practice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SubmitPracticeRequest {
    @NotBlank(message = "题库分类不能为空")
    private String courseId;

    @NotBlank(message = "题目ID不能为空")
    private String questionId;

    @NotBlank(message = "答案不能为空")
    private String answer;

    @NotBlank(message = "刷题模式不能为空")
    private String mode;
}
