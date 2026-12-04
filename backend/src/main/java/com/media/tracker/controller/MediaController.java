package com.media.tracker.controller;

import com.media.tracker.dto.MediaDto;
import com.media.tracker.dto.WatchHistoryDto;
import com.media.tracker.service.MediaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    /** GET /api/v1/media — full catalog */
    @GetMapping
    public ResponseEntity<List<MediaDto>> getAllMedia() {
        return ResponseEntity.ok(mediaService.getAllMedia());
    }

    /** GET /api/v1/media/{idOrSlug} */
    @GetMapping("/{idOrSlug}")
    public ResponseEntity<MediaDto> getMedia(@PathVariable String idOrSlug, Principal principal) {
        String username = principal != null ? principal.getName() : null;
        return ResponseEntity.ok(mediaService.getMediaBySlugOrId(idOrSlug, username));
    }

    /** GET /api/v1/media/{idOrSlug}/season/{seasonNumber} */
    @GetMapping("/{idOrSlug}/season/{seasonNumber}")
    public ResponseEntity<com.media.tracker.dto.MediaSeasonDto> getSeasonDetails(
            @PathVariable String idOrSlug, 
            @PathVariable Integer seasonNumber, 
            Principal principal) {
        String username = principal != null ? principal.getName() : null;
        return ResponseEntity.ok(mediaService.getSeasonDetails(idOrSlug, seasonNumber, username));
    }

    /** GET /api/v1/media/search?q=... */
    @GetMapping("/search")
    public ResponseEntity<List<MediaDto>> search(@RequestParam("q") String query) {
        return ResponseEntity.ok(mediaService.searchMedia(query));
    }

    /** GET /api/v1/media/history — current user's watch history */
    @GetMapping("/history")
    public ResponseEntity<List<WatchHistoryDto>> getHistory(Principal principal) {
        return ResponseEntity.ok(mediaService.getHistoryForUser(principal.getName()));
    }

    /** GET /api/v1/media/stats */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getStats(Principal principal) {
        return ResponseEntity.ok(mediaService.getStatsForUser(principal.getName()));
    }

    /** GET /api/v1/media/activity/friends */
    @GetMapping("/activity/friends")
    public ResponseEntity<List<WatchHistoryDto>> getFriendActivity(Principal principal) {
        return ResponseEntity.ok(mediaService.getFriendActivity(principal.getName()));
    }

    /** POST /api/v1/media/{id}/watchlist — add to watchlist */
    @PostMapping("/{id}/watchlist")
    public ResponseEntity<WatchHistoryDto> addToWatchlist(@PathVariable UUID id, Principal principal) {
        return ResponseEntity.ok(mediaService.addToWatchlist(principal.getName(), id));
    }

    /** DELETE /api/v1/media/{id}/watchlist — remove from watchlist (entire media) */
    @DeleteMapping("/{id}/watchlist")
    public ResponseEntity<Void> removeFromWatchlist(@PathVariable UUID id, Principal principal) {
        mediaService.removeFromWatchlist(principal.getName(), id);
        return ResponseEntity.noContent().build();
    }

    /** DELETE /api/v1/media/history/{historyId} — remove specific history item */
    @DeleteMapping("/history/{historyId}")
    public ResponseEntity<Void> removeHistoryItem(@PathVariable UUID historyId, Principal principal) {
        mediaService.removeHistoryItem(principal.getName(), historyId);
        return ResponseEntity.noContent().build();
    }

    /** POST /api/v1/media/{id}/episode/{episodeId}/watch */
    @PostMapping("/{id}/episode/{episodeId}/watch")
    public ResponseEntity<WatchHistoryDto> watchEpisode(
            @PathVariable UUID id, 
            @PathVariable UUID episodeId, 
            Principal principal) {
        return ResponseEntity.ok(mediaService.watchEpisode(principal.getName(), id, episodeId));
    }
}
