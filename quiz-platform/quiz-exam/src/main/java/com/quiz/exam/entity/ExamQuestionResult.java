package com.quiz.exam.entity;

import lombok.Data;

@Data
public class ExamQuestionResult {
    private String questionId;
    private String studentAnswer;
    private Boolean correct;
    private Double score;
}
