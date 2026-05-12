package com.quiz.practice.controller;

import com.quiz.common.response.R;
import com.quiz.practice.dto.PracticeProgressDTO;
import com.quiz.practice.dto.PracticeQuestionDTO;
import com.quiz.practice.dto.SubmitPracticeRequest;
import com.quiz.practice.dto.SubmitPracticeResultDTO;
import com.quiz.practice.dto.WrongBookItemDTO;
import com.quiz.practice.service.PracticeService;
import com.quiz.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/practice")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class PracticeController {

    private final PracticeService practiceService;

    @GetMapping("/progress")
    public R<PracticeProgressDTO> getProgress(Authentication authentication, @RequestParam String courseId) {
        return R.ok(practiceService.getProgress((User) authentication.getPrincipal(), courseId));
    }

    @GetMapping("/next")
    public R<PracticeQuestionDTO> getNextQuestion(Authentication authentication, @RequestParam String courseId) {
        return R.ok(practiceService.getNextQuestion((User) authentication.getPrincipal(), courseId));
    }

    @GetMapping("/random")
    public R<PracticeQuestionDTO> getRandomQuestion(
            Authentication authentication,
            @RequestParam String courseId,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String tags) {
        List<String> tagList = StringUtils.hasText(tags)
                ? List.of(tags.split(",")).stream().map(String::trim).filter(StringUtils::hasText).toList()
                : List.of();
        return R.ok(practiceService.getRandomQuestion((User) authentication.getPrincipal(), courseId, difficulty, tagList));
    }

    @PostMapping("/submit")
    public R<SubmitPracticeResultDTO> submit(Authentication authentication, @Valid @RequestBody SubmitPracticeRequest request) {
        return R.ok(practiceService.submit((User) authentication.getPrincipal(), request));
    }

    @GetMapping("/wrong-book")
    public R<List<WrongBookItemDTO>> listWrongBook(Authentication authentication, @RequestParam(required = false) String courseId) {
        return R.ok(practiceService.listWrongBook((User) authentication.getPrincipal(), courseId));
    }
}
