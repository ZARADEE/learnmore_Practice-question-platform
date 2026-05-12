package com.quiz.practice.dto;

import com.quiz.question.admin.dto.QuestionOptionPayload;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class WrongBookItemDTO {
    private String id;
    private String courseId;
    private String courseName;
    private String type;
    private String difficulty;
    private Integer score;
    private String content;
    private List<QuestionOptionPayload> options = new ArrayList<>();
    private String answer;
    private String answerAnalysis;
    private List<String> tags = new ArrayList<>();
    private String studentAnswer;
    private int wrongCount;
    private LocalDateTime lastWrongAt;
}
