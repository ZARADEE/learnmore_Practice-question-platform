package com.quiz.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class SubmitExamRequest {
    @NotBlank(message = "examId is required")
    private String examId;

    @NotNull(message = "answers is required")
    private Map<String, String> answers;
}
