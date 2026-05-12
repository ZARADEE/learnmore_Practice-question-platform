package com.quiz.practice.dto;

import lombok.Data;

@Data
public class PracticeProgressDTO {
    private int totalAttempted;
    private int totalCorrect;
    private double accuracyRate;
    private int streakCount;
    private int bestStreak;
    private int totalWrong;
    private int todayCount;
    private int completedCount;
}
