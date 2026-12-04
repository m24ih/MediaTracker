package com.media.tracker.service;

import com.media.tracker.dto.MediaDto;
import com.media.tracker.dto.WatchHistoryDto;
import com.media.tracker.model.entity.Media;
import com.media.tracker.model.entity.User;
import com.media.tracker.model.entity.WatchHistory;
import com.media.tracker.repository.MediaRepository;
import com.media.tracker.repository.UserRepository;
import com.media.tracker.repository.WatchHistoryRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.Collections;

@Service
@Transactional(readOnly = true)
public class MediaService {

    private final MediaRepository mediaRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final UserRepository userRepository;
    private final com.media.tracker.repository.MediaSeasonRepository mediaSeasonRepository;
    private final com.media.tracker.repository.MediaEpisodeRepository mediaEpisodeRepository;
    private final TmdbSyncService tmdbSyncService;

    public MediaService(MediaRepository mediaRepository,
                        WatchHistoryRepository watchHistoryRepository,
                        UserRepository userRepository,
                        com.media.tracker.repository.MediaSeasonRepository mediaSeasonRepository,
                        com.media.tracker.repository.MediaEpisodeRepository mediaEpisodeRepository,
                        @org.springframework.context.annotation.Lazy TmdbSyncService tmdbSyncService) {
        this.mediaRepository = mediaRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.userRepository = userRepository;
        this.mediaSeasonRepository = mediaSeasonRepository;
        this.mediaEpisodeRepository = mediaEpisodeRepository;
        this.tmdbSyncService = tmdbSyncService;
    }

    public List<MediaDto> getAllMedia() {
        return mediaRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public List<MediaDto> searchMedia(String query) {
        return mediaRepository.findByTitleContainingIgnoreCase(query).stream()
                .map(this::toDto)
                .toList();
    }

    public MediaDto getMediaBySlugOrId(String idOrSlug, String username) {
        Media media;
        try {
            UUID id = UUID.fromString(idOrSlug);
            media = mediaRepository.findById(id).orElse(null);
        } catch (IllegalArgumentException e) {
            media = mediaRepository.findBySlug(idOrSlug).orElse(null);
        }
        
        if (media == null) {
            throw new IllegalArgumentException("Media not found: " + idOrSlug);
        }
        
        // Ensure details are synced
        media = tmdbSyncService.syncMediaDetails(media);
        
        return toDtoWithSeasons(media, username);
    }

    public com.media.tracker.dto.MediaSeasonDto getSeasonDetails(String idOrSlug, Integer seasonNumber, String username) {
        Media media;
        try {
            UUID id = UUID.fromString(idOrSlug);
            media = mediaRepository.findById(id).orElse(null);
        } catch (IllegalArgumentException e) {
            media = mediaRepository.findBySlug(idOrSlug).orElse(null);
        }
        
        if (media == null) {
            throw new IllegalArgumentException("Media not found: " + idOrSlug);
        }
        
        // Ensure media details are synced so we have the seasons
        media = tmdbSyncService.syncMediaDetails(media);
        
        com.media.tracker.model.entity.MediaSeason season = mediaSeasonRepository.findByMediaIdOrderBySeasonNumberAsc(media.getId()).stream()
            .filter(s -> s.getSeasonNumber().equals(seasonNumber))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Season not found"));
            
        tmdbSyncService.syncSeasonEpisodes(season);

        Set<UUID> watchedEpisodeIds = Collections.emptySet();
        if (username != null) {
            try {
                User user = findUser(username);
                watchedEpisodeIds = watchHistoryRepository.findWatchedEpisodeIdsByUserIdAndSeasonId(user.getId(), season.getId());
            } catch (UsernameNotFoundException ignored) {}
        }
        
        final Set<UUID> finalWatchedIds = watchedEpisodeIds;
        
        java.util.List<com.media.tracker.dto.MediaEpisodeDto> eps = mediaEpisodeRepository.findBySeasonIdOrderByEpisodeNumberAsc(season.getId()).stream()
            .map(e -> new com.media.tracker.dto.MediaEpisodeDto(
                e.getId(), e.getEpisodeNumber(), e.getTitle(), e.getOverview(),
                e.getPosterUrl(), e.getReleaseDate(), e.getRuntime(), e.getTmdbScore(), finalWatchedIds.contains(e.getId())
            )).toList();
            
        int watchedCount = (int) eps.stream().filter(com.media.tracker.dto.MediaEpisodeDto::watched).count();
            
        return new com.media.tracker.dto.MediaSeasonDto(
            season.getId(), season.getSeasonNumber(), season.getTitle(), season.getPosterUrl(), 
            season.getReleaseDate(), season.getEpisodeCount(), season.getTmdbScore(), watchedCount, eps
        );
    }

    public List<WatchHistoryDto> getHistoryForUser(String username) {
        User user = findUser(username);
        return watchHistoryRepository.findByUserIdOrderByWatchedAtDesc(user.getId(), org.springframework.data.domain.Pageable.unpaged()).stream()
                .map(this::toHistoryDto)
                .toList();
    }

    public List<WatchHistoryDto> getRecentActivityForUser(String username) {
        User user = findUser(username);
        return watchHistoryRepository.findByUserIdOrderByWatchedAtDesc(user.getId(), org.springframework.data.domain.PageRequest.of(0, 50)).stream()
                .map(this::toHistoryDto)
                .toList();
    }

    public Map<String, Long> getStatsForUser(String username) {
        User user = findUser(username);
        long movies = watchHistoryRepository.countByUserIdAndMediaType(user.getId(), "MOVIE");
        long tv = watchHistoryRepository.countByUserIdAndMediaType(user.getId(), "TV");
        return Map.of(
                "movies", movies,
                "tvEpisodes", tv,
                "total", movies + tv
        );
    }

    public List<WatchHistoryDto> getFriendActivity(String username) {
        User user = findUser(username);
        return watchHistoryRepository.findFriendActivity(user.getId()).stream()
                .map(this::toHistoryDto)
                .toList();
    }

    @Transactional
    public WatchHistoryDto addToWatchlist(String username, UUID mediaId) {
        User user = findUser(username);
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new IllegalArgumentException("Media not found: " + mediaId));

        if (watchHistoryRepository.existsByUserIdAndMediaId(user.getId(), mediaId)) {
            throw new IllegalStateException("Already in watchlist");
        }

        WatchHistory wh = new WatchHistory();
        wh.setUser(user);
        wh.setMedia(media);
        wh.setStatus("WATCHING");
        wh.setWatchedAt(Instant.now());
        WatchHistory saved = watchHistoryRepository.save(wh);
        return toHistoryDto(saved);
    }

    @Transactional
    public void removeFromWatchlist(String username, UUID mediaId) {
        User user = findUser(username);
        watchHistoryRepository.findByUserId(user.getId()).stream()
                .filter(wh -> wh.getMedia().getId().equals(mediaId))
                .forEach(watchHistoryRepository::delete);
    }

    @Transactional
    public void removeHistoryItem(String username, UUID historyId) {
        User user = findUser(username);
        watchHistoryRepository.findById(historyId).ifPresent(wh -> {
            if (wh.getUser().getId().equals(user.getId())) {
                watchHistoryRepository.delete(wh);
            }
        });
    }

    @Transactional
    public WatchHistoryDto watchEpisode(String username, UUID mediaId, UUID episodeId) {
        User user = findUser(username);
        Media media = mediaRepository.findById(mediaId)
                .orElseThrow(() -> new IllegalArgumentException("Media not found: " + mediaId));
        com.media.tracker.model.entity.MediaEpisode episode = mediaEpisodeRepository.findById(episodeId)
                .orElseThrow(() -> new IllegalArgumentException("Episode not found: " + episodeId));

        if (watchHistoryRepository.existsByUserIdAndEpisodeId(user.getId(), episodeId)) {
            throw new IllegalStateException("Episode already watched");
        }

        WatchHistory wh = new WatchHistory();
        wh.setUser(user);
        wh.setMedia(media);
        wh.setEpisode(episode);
        wh.setSeasonNumber(episode.getSeason().getSeasonNumber());
        wh.setEpisodeNumber(episode.getEpisodeNumber());
        wh.setEpisodeTitle(episode.getTitle());
        wh.setStatus("WATCHED");
        wh.setWatchedAt(Instant.now());
        
        WatchHistory saved = watchHistoryRepository.save(wh);
        return toHistoryDto(saved);
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private MediaDto toDto(Media m) {
        return new MediaDto(
            m.getId(), m.getTitle(), m.getExternalId(), m.getType(), m.getPosterUrl(), 
            m.getRuntime(), m.getSlug(), m.getOverview(), null, null
        );
    }

    private MediaDto toDtoWithSeasons(Media m, String username) {
        List<com.media.tracker.dto.MediaSeasonDto> seasonDtos = null;
        WatchHistoryDto userHistory = null;
        
        User user = null;
        if (username != null) {
            try {
                user = findUser(username);
            } catch (Exception ignored) {}
        }
        
        final User finalUser = user;

        if ("TV".equals(m.getType())) {
            seasonDtos = mediaSeasonRepository.findByMediaIdOrderBySeasonNumberAsc(m.getId()).stream()
                .map(s -> {
                    Set<UUID> watchedEpisodeIds = Collections.emptySet();
                    if (finalUser != null) {
                        watchedEpisodeIds = watchHistoryRepository.findWatchedEpisodeIdsByUserIdAndSeasonId(finalUser.getId(), s.getId());
                    }
                    final Set<UUID> finalWatchedIds = watchedEpisodeIds;
                    
                    java.util.List<com.media.tracker.dto.MediaEpisodeDto> eps = mediaEpisodeRepository.findBySeasonIdOrderByEpisodeNumberAsc(s.getId()).stream()
                        .map(e -> new com.media.tracker.dto.MediaEpisodeDto(
                            e.getId(), e.getEpisodeNumber(), e.getTitle(), e.getOverview(),
                            e.getPosterUrl(), e.getReleaseDate(), e.getRuntime(), e.getTmdbScore(), finalWatchedIds.contains(e.getId())
                        )).toList();
                        
                    int watchedCount = (int) eps.stream().filter(com.media.tracker.dto.MediaEpisodeDto::watched).count();
                        
                    return new com.media.tracker.dto.MediaSeasonDto(
                        s.getId(), s.getSeasonNumber(), s.getTitle(), s.getPosterUrl(), 
                        s.getReleaseDate(), s.getEpisodeCount(), s.getTmdbScore(), watchedCount, eps
                    );
                }).toList();
                
            // Generate aggregate history for TV
            if (finalUser != null && seasonDtos != null && !seasonDtos.isEmpty()) {
                int totalEps = seasonDtos.stream().mapToInt(com.media.tracker.dto.MediaSeasonDto::episodeCount).sum();
                int totalWatched = seasonDtos.stream().mapToInt(com.media.tracker.dto.MediaSeasonDto::watchedEpisodes).sum();
                if (totalWatched > 0) {
                    List<WatchHistory> history = watchHistoryRepository.findByUserId(finalUser.getId()).stream()
                        .filter(wh -> wh.getMedia().getId().equals(m.getId()))
                        .sorted(java.util.Comparator.comparing(WatchHistory::getWatchedAt))
                        .toList();
                        
                    if (!history.isEmpty()) {
                        WatchHistory first = history.get(0);
                        WatchHistory last = history.get(history.size() - 1);
                        userHistory = new WatchHistoryDto(
                            first.getId(), m.getId(), m.getTitle(), m.getType(), m.getPosterUrl(), m.getSlug(), 
                            first.getWatchedAt(), last.getWatchedAt(), last.getWatchedAt(), null, null, null, username 
                        );
                    }
                }
            }
        } else {
            // For Movies
            if (finalUser != null) {
                userHistory = watchHistoryRepository.findByUserId(finalUser.getId()).stream()
                    .filter(wh -> wh.getMedia().getId().equals(m.getId()))
                    .findFirst()
                    .map(this::toHistoryDto)
                    .orElse(null);
            }
        }
        
        return new MediaDto(
            m.getId(), m.getTitle(), m.getExternalId(), m.getType(), m.getPosterUrl(), 
            m.getRuntime(), m.getSlug(), m.getOverview(), seasonDtos, userHistory
        );
    }

    private WatchHistoryDto toHistoryDto(WatchHistory wh) {
        return new WatchHistoryDto(
                wh.getId(),
                wh.getMedia().getId(),
                wh.getMedia().getTitle(),
                wh.getMedia().getType(),
                wh.getMedia().getPosterUrl(),
                wh.getMedia().getSlug(),
                wh.getWatchedAt(), // startedAt placeholder
                wh.getWatchedAt(), // endedAt placeholder
                wh.getWatchedAt(),
                wh.getSeasonNumber(),
                wh.getEpisodeNumber(),
                wh.getEpisodeTitle(),
                wh.getUser().getUsername()
        );
    }
}
