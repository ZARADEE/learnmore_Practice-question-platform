package com.quiz.user.dto;

import com.quiz.common.enums.Role;
import com.quiz.common.enums.UserStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserDTO {
    private String id;
    private String username;
    private String realName;
    private String studentId;
    private String email;
    private Role role;
    private UserStatus status;
    private LocalDateTime createdAt;
}
