package com.quiz.common.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * 排行榜服务（基于Redis ZSET）
 */
@Service
@RequiredArgsConstructor
public class RankingService {

    private static final String PRACTICE_RANKING_KEY = "ranking:practice";
    private static final String EXAM_RANKING_KEY = "ranking:exam";

    private final CacheService cacheService;

    public void updatePracticeScore(String userId, double score) {
        cacheService.addRanking(PRACTICE_RANKING_KEY, userId, score);
    }

    public Set<ZSetOperations.TypedTuple<Object>> getPracticeRanking(int n) {
        return cacheService.getRankingTopNWithScores(PRACTICE_RANKING_KEY, n);
    }

    public Long getPracticeRankingPosition(String userId) {
        return normalizeRank(cacheService.getRankingPosition(PRACTICE_RANKING_KEY, userId));
    }

    public Double getPracticeScore(String userId) {
        return cacheService.getRankingScore(PRACTICE_RANKING_KEY, userId);
    }

    public void updateExamScore(String userId, double score) {
        Double currentScore = cacheService.getRankingScore(EXAM_RANKING_KEY, userId);
        double nextScore = currentScore == null ? score : Math.max(currentScore, score);
        cacheService.addRanking(EXAM_RANKING_KEY, userId, nextScore);
    }

    public Set<ZSetOperations.TypedTuple<Object>> getExamRanking(int n) {
        return cacheService.getRankingTopNWithScores(EXAM_RANKING_KEY, n);
    }

    public Long getExamRankingPosition(String userId) {
        return normalizeRank(cacheService.getRankingPosition(EXAM_RANKING_KEY, userId));
    }

    public Double getExamScore(String userId) {
        return cacheService.getRankingScore(EXAM_RANKING_KEY, userId);
    }

    private Long normalizeRank(Long zeroBasedRank) {
        return zeroBasedRank == null ? null : zeroBasedRank + 1;
    }
}
