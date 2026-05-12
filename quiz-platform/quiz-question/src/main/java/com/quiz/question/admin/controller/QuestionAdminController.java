package com.quiz.question.admin.controller;

import com.quiz.common.response.R;
import com.quiz.question.admin.dto.ImportQuestionsRequest;
import com.quiz.question.admin.dto.ImportQuestionsResult;
import com.quiz.question.admin.dto.QuestionAdminDTO;
import com.quiz.question.admin.dto.SaveQuestionRequest;
import com.quiz.question.admin.service.QuestionAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/questions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class QuestionAdminController {

    private final QuestionAdminService questionAdminService;

    @GetMapping
    public R<List<QuestionAdminDTO>> listQuestions(
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String keyword) {
        return R.ok(questionAdminService.listQuestions(courseId, type, difficulty, keyword));
    }

    @PostMapping
    public R<QuestionAdminDTO> createQuestion(@Valid @RequestBody SaveQuestionRequest request) {
        return R.ok(questionAdminService.createQuestion(request));
    }

    @PutMapping("/{id}")
    public R<QuestionAdminDTO> updateQuestion(@PathVariable String id, @Valid @RequestBody SaveQuestionRequest request) {
        return R.ok(questionAdminService.updateQuestion(id, request));
    }

    @DeleteMapping("/{id}")
    public R<Void> deleteQuestion(@PathVariable String id) {
        questionAdminService.deleteQuestion(id);
        return R.ok();
    }

    @PostMapping("/import")
    public R<ImportQuestionsResult> importQuestions(@Valid @RequestBody ImportQuestionsRequest request) {
        return R.ok(questionAdminService.importQuestions(request.getCourseId(), request.getQuestions()));
    }

    @GetMapping("/count")
    public R<Long> countQuestions() {
        return R.ok(questionAdminService.countQuestions());
    }
}
