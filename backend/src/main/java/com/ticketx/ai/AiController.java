package com.ticketx.ai;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "AI", description = "AI-powered movie recommendations")
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiRecommendService service;

    /**
     * GET /api/v1/ai/recommend?mood=action&language=Hindi&cityId=1
     *
     * Public endpoint — no JWT required.
     * Returns AI-picked movies matching the user's mood.
     * Falls back to rule-based picks if OpenAI key is not configured.
     */
    @Operation(summary = "Get AI movie recommendations by mood")
    @GetMapping("/recommend")
    public ResponseEntity<AiDto.RecommendResponse> recommend(
            @RequestParam(required = false) String mood,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Long   cityId
    ) {
        var req  = new AiDto.RecommendRequest(mood, language, cityId);
        var resp = service.recommend(req);
        return ResponseEntity.ok(resp);
    }
}
