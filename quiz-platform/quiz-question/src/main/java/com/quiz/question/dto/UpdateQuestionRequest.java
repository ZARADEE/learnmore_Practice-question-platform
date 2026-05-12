package com.quiz.question.dto;

import lombok.Data;
import java.util.List;

@Data
public class UpdateQuestionRequest {
    private String content;
    private List<OptionRequest> options;
    private String answer;
    private Integer difficulty;
    private List<String> tags;
    private String analysis;
}
