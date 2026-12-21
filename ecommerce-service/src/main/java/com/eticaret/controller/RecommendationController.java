package com.eticaret.controller;

import com.eticaret.dto.RecommendationResponse;
import com.eticaret.pattern.recommendation.RecommendationType;
import com.eticaret.service.RecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    /**
     * Örnekler:
     *  /api/recommendations?productId=1            (otomatik, akıllı seçim)
     *  /api/recommendations?productId=1&type=SAME_CATEGORY
     *  /api/recommendations?type=POPULAR&limit=3
     *  /api/recommendations?productId=1&useAi=true  (önce yapay zekâ, sonra kurallı zincir)
     */
    @GetMapping
    public RecommendationResponse recommend(@RequestParam(required = false) Long productId,
                                            @RequestParam(required = false) RecommendationType type,
                                            @RequestParam(defaultValue = "5") int limit,
                                            @RequestParam(defaultValue = "false") boolean useAi) {
        return recommendationService.recommend(productId, type, limit, useAi);
    }
}
