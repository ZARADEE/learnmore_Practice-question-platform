package com.quiz.exam.entity;

import lombok.Data;

@Data
public class ExamSection {
    private String type;
    private int count;
    private int scorePerQuestion;
}
