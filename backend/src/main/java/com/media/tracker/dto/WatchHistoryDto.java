package com.media.tracker.dto;

import java.time.Instant;
import java.util.UUID;

public record WatchHistoryDto(
    UUID id,
    UUID mediaId,
    String mediaTitle,
    String mediaType,
    String mediaPosterUrl,
    String mediaSlug,
    java.time.Instant startedAt,
    java.time.Instant endedAt,
    Instant watchedAt,
    Integer seasonNumber,
    Integer episodeNumber,
    String episodeTitle,
    String username
) {}
