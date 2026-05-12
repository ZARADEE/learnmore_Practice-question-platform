package com.quiz.exam.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudentExamDTO extends ExamDTO {
    private boolean submitted;
    private String resultId;
    private Double score;
    private String resultStatus;
    private LocalDateTime submittedAt;
}
