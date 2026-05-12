package com.quiz.question.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SaveQuestionRequest {

    @NotBlank(message = "Question bank category is required")
    private String courseId;

    @NotBlank(message = "Question type is required")
    private String type;

    @NotBlank(message = "Difficulty is required")
    private String difficulty;

    @NotNull(message = "Score is required")
    @Min(value = 1, message = "Score must be greater than 0")
    private Integer score;

    @NotBlank(message = "Content is required")
    private String content;

    @Valid
    private List<QuestionOptionPayload> options = new ArrayList<>();

    @NotBlank(message = "Answer is required")
    private String answer;

    private String answerAnalysis;

    private List<String> tags = new ArrayList<>();
}