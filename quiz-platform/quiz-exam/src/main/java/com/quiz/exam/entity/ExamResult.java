package com.quiz.exam.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "exam_results")
public class ExamResult {
    @Id
    private String id;

    private String examId;
    private String examName;
    private String courseId;
    private String courseName;

    private String studentId;
    private String studentName;

    private Double score;
    private Double fullScore;
    private Double objectiveScore;
    private Double subjectiveScore;
    private double accuracyRate;

    private int correctCount;
    private int wrongCount;
    private int pendingCount;

    private LocalDateTime submitTime;
    private String status;

    private List<ExamQuestionResult> questionResults = new ArrayList<>();
}
