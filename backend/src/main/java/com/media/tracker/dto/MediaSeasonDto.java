package com.media.tracker.dto;

import java.time.LocalDate;
import java.util.UUID;

public record MediaSeasonDto(
    UUID id,
    Integer seasonNumber,
    String title,
    String posterUrl,
    LocalDate releaseDate,
    Integer episodeCount,
    Double tmdbScore,
    Integer watchedEpisodes,
    java.util.List<MediaEpisodeDto> episodes
) {}
