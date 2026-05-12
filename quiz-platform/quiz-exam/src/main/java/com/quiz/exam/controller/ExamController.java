package com.quiz.exam.controller;

import com.quiz.common.response.R;
import com.quiz.exam.dto.ExamDetailDTO;
import com.quiz.exam.dto.ExamDTO;
import com.quiz.exam.dto.GenerateExamRequest;
import com.quiz.exam.dto.SaveExamRequest;
import com.quiz.exam.dto.StudentExamDTO;
import com.quiz.exam.dto.SubmitExamRequest;
import com.quiz.exam.entity.ExamResult;
import com.quiz.exam.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<List<ExamDTO>> listExams(@RequestParam(required = false) String keyword) {
        return R.ok(examService.listExams(keyword));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamDetailDTO> getExamDetail(@PathVariable String id) {
        return R.ok(examService.getExamDetail(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamDTO> createExam(@Valid @RequestBody SaveExamRequest request) {
        return R.ok(examService.createExam(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamDTO> updateExam(@PathVariable String id, @Valid @RequestBody SaveExamRequest request) {
        return R.ok(examService.updateExam(id, request));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamDTO> generateExam(@Valid @RequestBody GenerateExamRequest request) {
        return R.ok(examService.generateExam(request));
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ExamDTO> publishExam(@PathVariable String id) {
        return R.ok(examService.publishExam(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> deleteExam(@PathVariable String id) {
        examService.deleteExam(id);
        return R.ok();
    }

    @GetMapping("/count")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Long> countExams() {
        return R.ok(examService.countExams());
    }

    @GetMapping("/student/available")
    @PreAuthorize("hasRole('STUDENT')")
    public R<List<StudentExamDTO>> listStudentExams(Authentication authentication) {
        return R.ok(examService.listStudentExams(authentication));
    }

    @GetMapping("/student/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public R<ExamDetailDTO> getStudentExam(@PathVariable String id, Authentication authentication) {
        return R.ok(examService.getExamForStudent(id, authentication));
    }

    @PostMapping("/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public R<ExamResult> submitExam(@Valid @RequestBody SubmitExamRequest request, Authentication authentication) {
        return R.ok(examService.submitExam(request, authentication));
    }

    @GetMapping("/{id}/results")
    @PreAuthorize("hasRole('ADMIN')")
    public R<List<ExamResult>> getExamResults(@PathVariable String id) {
        return R.ok(examService.getExamResults(id));
    }
}
