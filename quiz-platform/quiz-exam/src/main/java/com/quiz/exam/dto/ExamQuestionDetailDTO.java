package com.quiz.exam.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ExamQuestionDetailDTO {
    private String questionId;
    private int sortOrder;
    private String type;
    private String difficulty;
    private int score;
    private String content;
    private List<ExamQuestionOptionDTO> options = new ArrayList<>();
    private String answer;
    private String answerAnalysis;
    private List<String> tags = new ArrayList<>();
    private String studentAnswer;
    private Boolean correct;
    private Double awardedScore;
}
