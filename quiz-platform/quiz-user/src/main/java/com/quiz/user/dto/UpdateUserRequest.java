package com.quiz.user.dto;

import com.quiz.common.enums.Role;
import com.quiz.common.enums.UserStatus;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class UpdateUserRequest {
    private String username;
    private String realName;
    private String studentId;

    @Email(message = "Email format is invalid")
    private String email;

    private Role role;
    private UserStatus status;
}