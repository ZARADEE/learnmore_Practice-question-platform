package com.quiz.question.admin.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class QuestionAdminDTO {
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
    private LocalDateTime createTime;
}
