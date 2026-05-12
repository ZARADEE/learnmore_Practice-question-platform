package com.quiz.question.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ImportQuestionsRequest {
    @NotBlank(message = "题库分类不能为空")
    private String courseId;

    @Valid
    @NotEmpty(message = "题目列表不能为空")
    private List<SaveQuestionRequest> questions;
}
