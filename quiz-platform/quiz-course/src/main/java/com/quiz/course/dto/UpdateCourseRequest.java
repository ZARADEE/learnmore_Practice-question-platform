package com.quiz.course.dto;

import lombok.Data;

@Data
public class UpdateCourseRequest {
    private String name;
    private String code;
    private String description;
    private String status;
}
