package com.quiz.question.admin.entity;

import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "questions")
public class QuestionRecord {

    @Id
    private String id;

    private String courseId;

    private String type;

    private String difficulty;

    private Integer score;

    private String content;

    private List<QuestionOptionRecord> options = new ArrayList<>();

    private String answer;

    private String answerAnalysis;

    private List<String> tags = new ArrayList<>();

    @CreatedDate
    private LocalDateTime createTime;

    @LastModifiedDate
    private LocalDateTime updateTime;
}
