package com.quiz.init;

import com.quiz.common.enums.Role;
import com.quiz.course.entity.Course;
import com.quiz.course.repository.CourseRepository;
import com.quiz.user.entity.User;
import com.quiz.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminDataInitializer(
            UserRepository userRepository,
            CourseRepository courseRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfAbsent("admin", "123456", "Admin", "admin@quiz.com", Role.ADMIN);
        createUserIfAbsent("student", "12345678", "Student", "student@quiz.com", Role.STUDENT);

        createCourseIfAbsent("Java Basics Bank", "JAVA101", "Java basics question bank");
        createCourseIfAbsent("Data Structure Bank", "CS201", "Data structure question bank");
        createCourseIfAbsent("Computer Network Bank", "NET301", "Computer network question bank");
    }

    private void createUserIfAbsent(String username, String password, String realName, String email, Role role) {
        if (userRepository.existsByUsername(username)) {
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setEmail(email);
        user.setRole(role);
        userRepository.save(user);
    }

    private void createCourseIfAbsent(String name, String code, String description) {
        boolean exists = courseRepository.findAll().stream()
                .anyMatch(course -> name.equals(course.getName()));
        if (exists) {
            return;
        }

        Course course = new Course();
        course.setName(name);
        course.setCode(code);
        course.setDescription(description);
        course.setStatus("ACTIVE");
        courseRepository.save(course);
    }
}