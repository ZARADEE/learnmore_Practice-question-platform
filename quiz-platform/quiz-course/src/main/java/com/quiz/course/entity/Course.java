package com.quiz.course.entity;

import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "courses")
public class Course {

    @Id
    private String id;

    private String name;

    private String code;

    private String description;

    private String status = "ACTIVE";

    private List<String> tags = new ArrayList<>();

    @CreatedDate
    private LocalDateTime createdAt;

    private boolean deleted = false;

    private LocalDateTime deletedAt;
}
