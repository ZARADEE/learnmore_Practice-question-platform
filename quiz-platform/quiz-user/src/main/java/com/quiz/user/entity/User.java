package com.quiz.user.entity;

import com.quiz.common.enums.Role;
import com.quiz.common.enums.UserStatus;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Indexed(unique = true)
    private String username;

    private String password;

    private String realName;

    @Indexed(sparse = true)
    private String studentId;

    @Indexed(unique = true)
    private String email;

    private Role role = Role.STUDENT;

    private String avatar = "/avatars/default.png";

    private List<String> courses = new ArrayList<>();

    private UserStatus status = UserStatus.ACTIVE;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}
