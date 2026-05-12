package com.quiz.init;

import com.quiz.common.enums.Role;
import com.quiz.user.entity.User;
import com.quiz.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfNotExists("admin", "123456", "管理员", "admin@quiz.com", Role.ADMIN);
        createUserIfNotExists("student", "12345678", "学生", "student@quiz.com", Role.STUDENT);
    }

    private void createUserIfNotExists(String username, String password, String realName, String email, Role role) {
        if (userRepository.existsByUsername(username)) {
            log.info("用户 [{}] 已存在，跳过初始化", username);
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setEmail(email);
        user.setRole(role);
        userRepository.save(user);
        log.info("初始化用户 [{}] 成功，角色: {}", username, role);
    }
}
