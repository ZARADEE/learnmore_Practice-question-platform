package com.quiz.analytics.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ScoreRecordDTO {
    private String id;
    private String examId;
    private String examName;
    private String courseName;
    private Double totalScore;
    private Double fullScore;
    private Double objectiveScore;
    private Double subjectiveScore;
    private double accuracyRate;
    private String status;
    private boolean reviewAvailable;
    private LocalDateTime submittedAt;
}
