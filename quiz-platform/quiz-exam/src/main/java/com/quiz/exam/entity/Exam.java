package com.quiz.exam.entity;

import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "exams")
public class Exam {

    @Id
    private String id;

    private String name;

    private String courseId;

    private int totalScore;

    private int duration;

    private int questionCount;

    private String status = "DRAFT";

    private List<ExamSection> sections = new ArrayList<>();

    private String generationMode = "MANUAL";

    @CreatedDate
    private LocalDateTime createdAt;
}
