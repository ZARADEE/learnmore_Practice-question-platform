package com.quiz.course.service;

import com.quiz.common.exception.BusinessException;
import com.quiz.course.dto.CourseDTO;
import com.quiz.course.dto.CreateCourseRequest;
import com.quiz.course.dto.UpdateCourseRequest;
import com.quiz.course.entity.Course;
import com.quiz.course.repository.CourseRepository;
import com.quiz.question.admin.service.QuestionAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final QuestionAdminService questionAdminService;

    public List<CourseDTO> listCourses(String keyword) {
        return courseRepository.findActiveCourses().stream()
                .filter(course -> matchesKeyword(course, keyword))
                .sorted(Comparator.comparing(
                        Course::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .map(this::toDTO)
                .toList();
    }

    public CourseDTO createCourse(CreateCourseRequest request) {
        Course course = new Course();
        course.setName(request.getName().trim());
        course.setCode(normalizeBlank(request.getCode()));
        course.setDescription(request.getDescription().trim());
        course.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus().trim() : "ACTIVE");
        return toDTO(courseRepository.save(course));
    }

    public CourseDTO updateCourse(String id, UpdateCourseRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question bank category not found"));

        if (course.isDeleted()) {
            throw new BusinessException("Question bank category has been deleted");
        }

        if (StringUtils.hasText(request.getName())) {
            course.setName(request.getName().trim());
        }
        if (request.getCode() != null) {
            course.setCode(normalizeBlank(request.getCode()));
        }
        if (StringUtils.hasText(request.getDescription())) {
            course.setDescription(request.getDescription().trim());
        }
        if (StringUtils.hasText(request.getStatus())) {
            course.setStatus(request.getStatus().trim());
        }

        return toDTO(courseRepository.save(course));
    }

    public void deleteCourse(String id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question bank category not found"));

        if (course.isDeleted()) {
            throw new BusinessException("Question bank category has already been deleted");
        }

        course.setDeleted(true);
        course.setDeletedAt(LocalDateTime.now());
        courseRepository.save(course);
    }

    public void restoreCourse(String id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question bank category not found"));

        if (!course.isDeleted()) {
            throw new BusinessException("Question bank category is not deleted");
        }

        course.setDeleted(false);
        course.setDeletedAt(null);
        courseRepository.save(course);
    }

    public long countCourses() {
        return courseRepository.countActiveCourses();
    }

    public Course getCourse(String id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Question bank category not found"));

        if (course.isDeleted()) {
            throw new BusinessException("Question bank category has been deleted");
        }

        return course;
    }

    private boolean matchesKeyword(Course course, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }

        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return contains(course.getName(), normalized)
                || contains(course.getDescription(), normalized)
                || contains(course.getCode(), normalized);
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

    private CourseDTO toDTO(Course course) {
        CourseDTO dto = new CourseDTO();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setCode(course.getCode());
        dto.setDescription(course.getDescription());
        dto.setStatus(course.getStatus());
        dto.setQuestionCount(questionAdminService.countByCourseId(course.getId()));
        return dto;
    }
}
