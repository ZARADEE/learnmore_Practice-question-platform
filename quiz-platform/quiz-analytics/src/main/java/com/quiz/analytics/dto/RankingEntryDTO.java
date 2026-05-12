package com.quiz.analytics.dto;

import lombok.Data;

@Data
public class RankingEntryDTO {
    private Long rank;
    private String userId;
    private String username;
    private String realName;
    private Double score;
    private boolean highlighted;
}
