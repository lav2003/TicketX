
package com.ticketx.ai;

import com.ticketx.catalog.Movie;
import com.ticketx.catalog.MovieRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AiRecommendService {

    private final MovieRepository movieRepository;

    /**
     * Rule-based movie recommendation engine.
     * Uses the complete movie catalogue, including movies without shows.
     */
    public AiDto.RecommendResponse recommend(AiDto.RecommendRequest req) {

        String language = normalize(req.language());
        String mood = normalize(req.mood());

        // Use the complete catalogue, not only movies with upcoming shows.
        List<Movie> candidates = movieRepository.findAll()
                .stream()
                .filter(movie -> language == null
                        || normalize(movie.getLanguage()) == null
                        || language.equals(normalize(movie.getLanguage())))
                .toList();

        if (candidates.isEmpty()) {
            return new AiDto.RecommendResponse(
                    "No movies found for your selected language. Try another language.",
                    List.of(),
                    false
            );
        }

        List<Movie> ranked = candidates.stream()
                .sorted(
                        Comparator
                                .comparingInt((Movie movie) ->
                                        moodScore(mood, movie.getGenre()))
                                .reversed()
                                .thenComparing(
                                        movie -> movie.getAvgScore() == null
                                                ? 0.0
                                                : movie.getAvgScore(),
                                        Comparator.reverseOrder()
                                )
                )
                .limit(3)
                .toList();

        List<AiDto.MovieRecommendation> recommendations = ranked.stream()
                .map(movie -> new AiDto.MovieRecommendation(
                        movie.getId(),
                        movie.getTitle(),
                        movie.getGenre(),
                        movie.getLanguage(),
                        recommendationReason(mood, movie.getGenre())
                ))
                .toList();

        String moodLabel = mood == null ? "any" : mood;

        return new AiDto.RecommendResponse(
                "Here are your smart movie picks for a "
                        + moodLabel + " mood 🎬",
                recommendations,
                false
        );
    }

    /**
     * Scores movies according to the selected mood.
     * Higher score means a better genre match.
     */
    private int moodScore(String mood, String genre) {

        if (mood == null || mood.isBlank() || genre == null) {
            return 1;
        }

        String g = genre.toLowerCase(Locale.ROOT);

        return switch (mood) {

            // Action and adventure
            case "action", "exciting", "adventure" ->
                    containsAny(g,
                            "action", "adventure", "superhero",
                            "martial arts", "war") ? 3 : 0;

            // Comedy and fun
            case "comedy", "funny", "light", "happy" ->
                    containsAny(g,
                            "comedy", "family", "animation") ? 3 : 0;

            // Horror
            case "horror", "scary", "fear", "terrifying" ->
                    containsAny(g,
                            "horror", "supernatural", "paranormal",
                            "slasher", "psychological horror") ? 3 : 0;

            // Thriller and suspense
            case "thriller", "thrilling", "suspense", "mystery" ->
                    containsAny(g,
                            "thriller", "mystery", "crime",
                            "suspense", "psychological", "action") ? 3 : 0;

            // Romance
            case "romance", "romantic", "love" ->
                    containsAny(g,
                            "romance", "romantic", "love") ? 3 : 0;

            // Science fiction
            case "sci-fi", "scifi", "science fiction", "science" ->
                    containsAny(g,
                            "sci-fi", "science fiction", "science-fiction",
                            "space", "cyberpunk") ? 3 : 0;

            // Fantasy
            case "fantasy", "magical", "magic" ->
                    containsAny(g,
                            "fantasy", "magic", "mythology",
                            "supernatural", "fairy tale") ? 3 : 0;

            // Drama
            case "drama", "emotional", "serious" ->
                    containsAny(g,
                            "drama", "biography", "history",
                            "historical", "family") ? 3 : 0;

            // Animation
            case "animation", "animated", "cartoon" ->
                    containsAny(g,
                            "animation", "animated", "cartoon") ? 3 : 0;

            default -> 1;
        };
    }

    /**
     * Generates a simple explanation for each recommendation.
     */
    private String recommendationReason(String mood, String genre) {

        if (moodScore(mood, genre) >= 3) {
            return "Its "
                    + (genre == null ? "story" : genre)
                    + " genre matches your "
                    + mood
                    + " mood.";
        }

        if (mood == null) {
            return "A smart pick based on its movie rating.";
        }

        return "A good alternative to add variety to your movie list.";
    }

    private boolean containsAny(String value, String... terms) {

        for (String term : terms) {
            if (value.contains(term)) {
                return true;
            }
        }

        return false;
    }

    private String normalize(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim().toLowerCase(Locale.ROOT);
    }
}
