package com.media.tracker.dto;

import java.time.LocalDate;
import java.util.UUID;

public record MediaEpisodeDto(
    UUID id,
    Integer episodeNumber,
    String title,
    String overview,
    String posterUrl,
    LocalDate releaseDate,
    Integer runtime,
    Double tmdbScore,
    Boolean watched
) {}
