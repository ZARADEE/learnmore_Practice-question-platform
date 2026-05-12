package com.quiz.exam.dto;

import lombok.Data;

@Data
public class ExamSectionDTO {
    private String type;
    private int count;
    private int scorePerQuestion;
}
