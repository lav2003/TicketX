package com.ticketx.ai;

import java.util.List;

public class AiDto {

    /** Request body for AI recommendation */
    public record RecommendRequest(
            String mood,        // e.g. "action", "romantic", "comedy"
            String language,    // e.g. "Hindi", "English" (optional)
            Long   cityId       // optional — to filter available movies
    ) {}

    /** One recommended movie in the AI response */
    public record MovieRecommendation(
            Long   id,
            String title,
            String genre,
            String language,
            String reason      // AI-generated explanation
    ) {}

    /** Full response */
    public record RecommendResponse(
            String                   summary,         // AI one-liner intro
            List<MovieRecommendation> recommendations,
            boolean                  aiPowered        // false when no OpenAI key
    ) {}
}
