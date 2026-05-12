package com.quiz.analytics.entity;

import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

@Data
@Document(collection = "score_records")
public class ScoreRecord {
    @Id
    private String id;

    private String userId;

    private String examId;

    private String examName;

    private String courseName;

    private Integer totalScore;

    private Integer fullScore;

    private Integer objectiveScore;

    private Integer subjectiveScore;

    private double accuracyRate;

    private String status;

    private LocalDateTime submittedAt;

    private List<ScoreQuestionResult> questionResults = new ArrayList<>();

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
