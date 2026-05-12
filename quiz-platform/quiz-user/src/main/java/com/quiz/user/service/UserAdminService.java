package com.quiz.user.service;

import com.quiz.common.enums.Role;
import com.quiz.common.enums.UserStatus;
import com.quiz.common.exception.BusinessException;
import com.quiz.user.dto.CreateUserRequest;
import com.quiz.user.dto.UpdateUserRequest;
import com.quiz.user.dto.UserDTO;
import com.quiz.user.entity.User;
import com.quiz.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserDTO> listUsers(String keyword, Role role) {
        return userRepository.findAll().stream()
                .filter(user -> role == null || user.getRole() == role)
                .filter(user -> matchesKeyword(user, keyword))
                .sorted(Comparator.comparing(
                        User::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .map(this::toDTO)
                .toList();
    }

    public UserDTO createUser(CreateUserRequest request) {
        validateNewUser(request.getUsername(), request.getEmail());

        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName().trim());
        user.setStudentId(normalizeBlank(request.getStudentId()));
        user.setEmail(request.getEmail().trim());
        user.setRole(request.getRole() == null ? Role.STUDENT : request.getRole());
        user.setStatus(request.getStatus() == null ? UserStatus.ACTIVE : request.getStatus());

        return toDTO(userRepository.save(user));
    }

    public UserDTO updateUser(String id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User not found"));

        if (StringUtils.hasText(request.getUsername())) {
            String username = request.getUsername().trim();
            if (userRepository.existsByUsernameAndIdNot(username, id)) {
                throw new BusinessException("Username already exists");
            }
            user.setUsername(username);
        }

        if (StringUtils.hasText(request.getRealName())) {
            user.setRealName(request.getRealName().trim());
        }

        if (request.getStudentId() != null) {
            user.setStudentId(normalizeBlank(request.getStudentId()));
        }

        if (StringUtils.hasText(request.getEmail())) {
            String email = request.getEmail().trim();
            if (userRepository.existsByEmailAndIdNot(email, id)) {
                throw new BusinessException("Email already exists");
            }
            user.setEmail(email);
        }

        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }

        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }

        return toDTO(userRepository.save(user));
    }

    public UserDTO updateStatus(String id, UserStatus status) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User not found"));
        user.setStatus(status);
        return toDTO(userRepository.save(user));
    }

    public long countUsers() {
        return userRepository.count();
    }

    private void validateNewUser(String username, String email) {
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Username already exists");
        }
        if (StringUtils.hasText(email) && userRepository.existsByEmail(email)) {
            throw new BusinessException("Email already exists");
        }
    }

    private boolean matchesKeyword(User user, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }

        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(user.getUsername(), normalized)
                || contains(user.getRealName(), normalized)
                || contains(user.getStudentId(), normalized)
                || contains(user.getEmail(), normalized);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private String normalizeBlank(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRealName(user.getRealName());
        dto.setStudentId(user.getStudentId());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setStatus(user.getStatus());
        dto.setCreatedAt(user.getCreatedAt());
        return dto;
    }
}