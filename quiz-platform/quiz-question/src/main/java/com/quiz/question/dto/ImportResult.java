package com.quiz.question.dto;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ImportResult {
    private Integer total;
    private Integer success;
    private Integer failed;
    private List<String> errors;
}
