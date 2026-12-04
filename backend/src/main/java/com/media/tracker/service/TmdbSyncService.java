package com.media.tracker.service;

import com.media.tracker.model.entity.Media;
import com.media.tracker.repository.MediaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TmdbSyncService {

    private static final Logger log = LoggerFactory.getLogger(TmdbSyncService.class);

    private final MediaRepository mediaRepository;
    private final com.media.tracker.repository.MediaSeasonRepository mediaSeasonRepository;
    private final com.media.tracker.repository.MediaEpisodeRepository mediaEpisodeRepository;
    private final RestTemplate restTemplate;

    @Value("${tmdb.api.key}")
    private String apiKey;

    @Value("${tmdb.api.base-url}")
    private String baseUrl;

    public TmdbSyncService(MediaRepository mediaRepository, 
                           com.media.tracker.repository.MediaSeasonRepository mediaSeasonRepository,
                           com.media.tracker.repository.MediaEpisodeRepository mediaEpisodeRepository,
                           RestTemplate restTemplate) {
        this.mediaRepository = mediaRepository;
        this.mediaSeasonRepository = mediaSeasonRepository;
        this.mediaEpisodeRepository = mediaEpisodeRepository;
        this.restTemplate = restTemplate;
    }

    // Her gece saat 03:00'da çalışır
    @Scheduled(cron = "0 0 3 * * ?")
    public void syncPopularMedia() {
        log.info("Starting scheduled TMDB sync...");
        syncMovies();
        syncTvShows();
        log.info("TMDB sync completed.");
    }

    @Transactional
    public void syncMovies() {
        String url = baseUrl + "/movie/popular?language=en-US&page=1";
        TmdbResponse response = fetchFromTmdb(url);
        
        if (response != null && response.results != null) {
            for (TmdbResult result : response.results) {
                saveOrUpdateMedia(String.valueOf(result.id), result.title, "MOVIE", result.poster_path);
            }
            log.info("Synced {} popular movies from TMDB", response.results.size());
        }
    }

    @Transactional
    public void syncTvShows() {
        String url = baseUrl + "/tv/popular?language=en-US&page=1";
        TmdbResponse response = fetchFromTmdb(url);
        
        if (response != null && response.results != null) {
            for (TmdbResult result : response.results) {
                // TV shows use "name" instead of "title" in TMDB API
                String title = result.title != null ? result.title : result.name;
                saveOrUpdateMedia(String.valueOf(result.id), title, "TV", result.poster_path);
            }
            log.info("Synced {} popular TV shows from TMDB", response.results.size());
        }
    }

    private void saveOrUpdateMedia(String externalId, String title, String type, String posterPath) {
        Media media = mediaRepository.findByExternalId(externalId).orElseGet(() -> {
            Media m = new Media();
            m.setExternalId(externalId);
            return m;
        });
        media.setTitle(title);
        media.setType(type);
        if (posterPath != null) {
            media.setPosterUrl("https://image.tmdb.org/t/p/w500" + posterPath);
        }
        
        // Ensure slug is set based on title
        if (media.getSlug() == null && title != null) {
            String slug = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
            // Basic conflict check
            if (mediaRepository.findBySlug(slug).isEmpty()) {
                media.setSlug(slug);
            } else {
                media.setSlug(slug + "-" + externalId);
            }
        }
        
        mediaRepository.save(media);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public Media syncMediaDetails(Media media) {
        if (media.getExternalId() == null) return media;
        
        String endpoint = media.getType().equals("TV") ? "/tv/" : "/movie/";
        String url = baseUrl + endpoint + media.getExternalId() + "?language=en-US";
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("accept", "application/json");

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<TmdbResult> response = restTemplate.exchange(url, HttpMethod.GET, entity, TmdbResult.class);
            TmdbResult result = response.getBody();
            
            if (result != null) {
                if (result.overview != null) {
                    media.setOverview(result.overview);
                }
                
                if (media.getType().equals("TV") && result.episode_run_time != null && !result.episode_run_time.isEmpty()) {
                    media.setRuntime(result.episode_run_time.get(0));
                } else if (result.runtime != null) {
                    media.setRuntime(result.runtime);
                }
                
                // Set slug with year if null
                if (media.getSlug() == null || !media.getSlug().matches(".*-\\d{4}$")) {
                    String title = media.getTitle() != null ? media.getTitle() : (result.title != null ? result.title : result.name);
                    String date = media.getType().equals("TV") ? result.first_air_date : result.release_date;
                    String year = (date != null && date.length() >= 4) ? date.substring(0, 4) : "";
                    
                    if (title != null) {
                        String slug = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
                        if (!year.isEmpty()) slug += "-" + year;
                        
                        // Basic conflict check
                        if (mediaRepository.findBySlug(slug).isEmpty() || mediaRepository.findBySlug(slug).get().getId().equals(media.getId())) {
                            media.setSlug(slug);
                        } else {
                            media.setSlug(slug + "-" + media.getExternalId());
                        }
                    }
                }
                
                final Media savedMedia = mediaRepository.save(media);
                
                // Sync Seasons if TV
                if (savedMedia.getType().equals("TV") && result.seasons != null) {
                    List<com.media.tracker.model.entity.MediaSeason> existingSeasons = mediaSeasonRepository.findByMediaIdOrderBySeasonNumberAsc(savedMedia.getId());
                    
                    for (TmdbSeason s : result.seasons) {
                        if (s.season_number == null || s.season_number == 0) continue; // Skip specials for now
                        
                        com.media.tracker.model.entity.MediaSeason season = existingSeasons.stream()
                            .filter(es -> es.getSeasonNumber().equals(s.season_number))
                            .findFirst()
                            .orElseGet(() -> {
                                com.media.tracker.model.entity.MediaSeason newSeason = new com.media.tracker.model.entity.MediaSeason();
                                newSeason.setMedia(savedMedia);
                                newSeason.setSeasonNumber(s.season_number);
                                return newSeason;
                            });
                            
                        season.setTitle(s.name);
                        if (s.poster_path != null) {
                            season.setPosterUrl("https://image.tmdb.org/t/p/w500" + s.poster_path);
                        }
                        if (s.air_date != null && !s.air_date.isEmpty()) {
                            try {
                                season.setReleaseDate(java.time.LocalDate.parse(s.air_date));
                            } catch (Exception e) { /* ignore parse error */ }
                        }
                        season.setEpisodeCount(s.episode_count);
                        season.setTmdbScore(s.vote_average);
                        
                        mediaSeasonRepository.save(season);
                    }
                }
                return savedMedia;
            }
        } catch (Exception e) {
            log.error("Error syncing details for media: " + media.getId(), e);
        }
        
        return media;
    }

    private TmdbResponse fetchFromTmdb(String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("accept", "application/json");

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<TmdbResponse> response = restTemplate.exchange(url, HttpMethod.GET, entity, TmdbResponse.class);
            return response.getBody();
        } catch (Exception e) {
            log.error("Error fetching data from TMDB url: " + url, e);
            return null;
        }
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void syncSeasonEpisodes(com.media.tracker.model.entity.MediaSeason season) {
        if (season.getMedia().getExternalId() == null) return;
        
        String url = baseUrl + "/tv/" + season.getMedia().getExternalId() + "/season/" + season.getSeasonNumber() + "?language=en-US";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("accept", "application/json");

            HttpEntity<String> entity = new HttpEntity<>(headers);
            ResponseEntity<TmdbSeasonDetailsResponse> response = restTemplate.exchange(url, HttpMethod.GET, entity, TmdbSeasonDetailsResponse.class);
            TmdbSeasonDetailsResponse result = response.getBody();
            
            if (result != null && result.episodes != null) {
                List<com.media.tracker.model.entity.MediaEpisode> existingEpisodes = mediaEpisodeRepository.findBySeasonIdOrderByEpisodeNumberAsc(season.getId());
                
                for (TmdbEpisode e : result.episodes) {
                    if (e.episode_number == null) continue;
                    
                    com.media.tracker.model.entity.MediaEpisode episode = existingEpisodes.stream()
                        .filter(ex -> ex.getEpisodeNumber().equals(e.episode_number))
                        .findFirst()
                        .orElseGet(() -> {
                            com.media.tracker.model.entity.MediaEpisode newEp = new com.media.tracker.model.entity.MediaEpisode();
                            newEp.setSeason(season);
                            newEp.setEpisodeNumber(e.episode_number);
                            return newEp;
                        });
                        
                    episode.setTitle(e.name);
                    episode.setOverview(e.overview);
                    if (e.still_path != null) {
                        episode.setPosterUrl("https://image.tmdb.org/t/p/w500" + e.still_path);
                    }
                    if (e.air_date != null && !e.air_date.isEmpty()) {
                        try {
                            episode.setReleaseDate(java.time.LocalDate.parse(e.air_date));
                        } catch (Exception ex) { /* ignore */ }
                    }
                    episode.setRuntime(e.runtime);
                    episode.setTmdbScore(e.vote_average);
                    
                    mediaEpisodeRepository.save(episode);
                }
            }
        } catch (Exception e) {
            log.error("Error syncing episodes for season: " + season.getId(), e);
        }
    }

    // Inner classes for JSON mapping
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbResponse {
        public List<TmdbResult> results;
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbResult {
        public Long id;
        public String title;
        public String name; // For TV shows
        public String poster_path;
        public Integer runtime; // For movies
        public List<Integer> episode_run_time; // For TV shows
        public String overview;
        public List<TmdbSeason> seasons;
        public String first_air_date; // TV
        public String release_date; // Movies
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbSeason {
        public Long id;
        public Integer season_number;
        public String name;
        public String poster_path;
        public String air_date;
        public Integer episode_count;
        public Double vote_average;
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbSeasonDetailsResponse {
        public List<TmdbEpisode> episodes;
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public static class TmdbEpisode {
        public Integer episode_number;
        public String name;
        public String overview;
        public String still_path;
        public String air_date;
        public Integer runtime;
        public Double vote_average;
    }
}
