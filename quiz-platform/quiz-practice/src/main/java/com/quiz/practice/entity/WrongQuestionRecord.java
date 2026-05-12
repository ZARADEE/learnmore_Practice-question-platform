package com.quiz.practice.entity;

import com.quiz.question.admin.entity.QuestionOptionRecord;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "practice_wrong_book")
@CompoundIndex(name = "idx_wrong_user_question", def = "{'userId': 1, 'courseId': 1, 'questionId': 1}", unique = true)
public class WrongQuestionRecord {
    @Id
    private String id;

    private String userId;

    private String courseId;

    private String questionId;

    private String type;

    private String difficulty;

    private Integer score;

    private String content;

    private List<QuestionOptionRecord> options = new ArrayList<>();

    private String answer;

    private String answerAnalysis;

    private List<String> tags = new ArrayList<>();

    private String studentAnswer;

    private int wrongCount;

    private LocalDateTime lastWrongAt;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
