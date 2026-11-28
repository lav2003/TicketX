package com.ticketx.catalog;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "movies")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 100)
    private String genre;           // "Action", "Drama", …

    @Column(length = 50)
    private String language;        // "Hindi", "English", …

    @Column(length = 10)
    private String rating;          // "U/A", "A", "U"

    private Integer durationMinutes;

    private LocalDate releaseDate;

    @Column(length = 600)
    private String description;

    @Column(length = 400)
    private String posterUrl;

    private Double avgScore;        // 0–10, updated periodically
}
