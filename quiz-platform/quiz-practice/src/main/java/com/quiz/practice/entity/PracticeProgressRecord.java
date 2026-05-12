package com.quiz.practice.entity;

import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "practice_progress")
@CompoundIndex(name = "idx_progress_user_course", def = "{'userId': 1, 'courseId': 1}", unique = true)
public class PracticeProgressRecord {
    @Id
    private String id;

    private String userId;

    private String courseId;

    private int totalAttempted;

    private int totalCorrect;

    private int streakCount;

    private int bestStreak;

    private int totalWrong;

    private int todayCount;

    private LocalDate lastPracticeDate;

    private int sequentialIndex;

    private List<String> completedQuestionIds = new ArrayList<>();

    private String currentQuestionId;

    private String currentQuestionMode;

    private boolean currentQuestionSubmitted;

    private Boolean currentQuestionCorrect;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
