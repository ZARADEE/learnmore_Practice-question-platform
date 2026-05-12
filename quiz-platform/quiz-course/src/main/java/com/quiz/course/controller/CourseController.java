package com.quiz.course.controller;

import com.quiz.common.response.R;
import com.quiz.course.dto.CourseDTO;
import com.quiz.course.dto.CreateCourseRequest;
import com.quiz.course.dto.UpdateCourseRequest;
import com.quiz.course.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','STUDENT')")
    public R<List<CourseDTO>> listCourses(@RequestParam(required = false) String keyword) {
        return R.ok(courseService.listCourses(keyword));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<CourseDTO> createCourse(@Valid @RequestBody CreateCourseRequest request) {
        return R.ok(courseService.createCourse(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<CourseDTO> updateCourse(@PathVariable String id, @RequestBody UpdateCourseRequest request) {
        return R.ok(courseService.updateCourse(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> deleteCourse(@PathVariable String id) {
        courseService.deleteCourse(id);
        return R.ok();
    }

    @GetMapping("/count")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Long> countCourses() {
        return R.ok(courseService.countCourses());
    }
}
