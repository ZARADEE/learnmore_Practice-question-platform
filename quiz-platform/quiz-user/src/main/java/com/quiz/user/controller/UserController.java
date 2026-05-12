package com.quiz.user.controller;

import com.quiz.common.enums.Role;
import com.quiz.common.response.R;
import com.quiz.user.dto.CreateUserRequest;
import com.quiz.user.dto.UpdateUserRequest;
import com.quiz.user.dto.UpdateUserStatusRequest;
import com.quiz.user.dto.UserDTO;
import com.quiz.user.service.UserAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserAdminService userAdminService;

    @GetMapping
    public R<List<UserDTO>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Role role) {
        return R.ok(userAdminService.listUsers(keyword, role));
    }

    @PostMapping
    public R<UserDTO> createUser(@Valid @RequestBody CreateUserRequest request) {
        return R.ok(userAdminService.createUser(request));
    }

    @PutMapping("/{id}")
    public R<UserDTO> updateUser(@PathVariable String id, @Valid @RequestBody UpdateUserRequest request) {
        return R.ok(userAdminService.updateUser(id, request));
    }

    @PutMapping("/{id}/status")
    public R<UserDTO> updateStatus(@PathVariable String id, @Valid @RequestBody UpdateUserStatusRequest request) {
        return R.ok(userAdminService.updateStatus(id, request.getStatus()));
    }

    @GetMapping("/count")
    public R<Long> countUsers() {
        return R.ok(userAdminService.countUsers());
    }
}
