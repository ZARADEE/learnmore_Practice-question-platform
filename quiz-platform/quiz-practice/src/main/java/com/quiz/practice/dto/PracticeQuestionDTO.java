package com.quiz.practice.dto;

import com.quiz.question.admin.dto.QuestionOptionPayload;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PracticeQuestionDTO {
    private String id;
    private String courseId;
    private String type;
    private String difficulty;
    private Integer score;
    private String content;
    private List<QuestionOptionPayload> options = new ArrayList<>();
    private String answer;
    private String answerAnalysis;
    private List<String> tags = new ArrayList<>();
}
