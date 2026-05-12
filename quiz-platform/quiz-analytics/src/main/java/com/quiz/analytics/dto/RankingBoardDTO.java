package com.quiz.analytics.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RankingBoardDTO {
    private String type;
    private Long currentUserRank;
    private Double currentUserScore;
    private List<RankingEntryDTO> entries = new ArrayList<>();
}
