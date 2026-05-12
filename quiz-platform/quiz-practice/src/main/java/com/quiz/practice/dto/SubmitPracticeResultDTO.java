package com.quiz.practice.dto;

import lombok.Data;

@Data
public class SubmitPracticeResultDTO {
    private boolean isCorrect;
    private String correctAnswer;
    private String answerAnalysis;
    private PracticeProgressDTO progress;
}
