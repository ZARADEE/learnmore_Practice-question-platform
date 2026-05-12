package com.quiz.course.dto;

import lombok.Data;

@Data
public class CourseDTO {
    private String id;
    private String name;
    private String code;
    private String description;
    private long questionCount;
    private String status;
}
