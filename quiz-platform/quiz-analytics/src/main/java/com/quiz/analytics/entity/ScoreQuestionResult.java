package com.quiz.analytics.entity;

import lombok.Data;

@Data
public class ScoreQuestionResult {
    private String questionId;
    private String studentAnswer;
    private Boolean correct;
    private Integer score;
}
