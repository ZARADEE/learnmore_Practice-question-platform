package com.quiz.question.admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ImportQuestionsResult {
    private int total;
    private int success;
    private int failed;
    private List<String> errors;
}
