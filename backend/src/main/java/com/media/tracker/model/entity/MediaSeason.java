package com.media.tracker.model.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "media_seasons", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"media_id", "season_number"})
})
public class MediaSeason {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "media_id", nullable = false)
    private Media media;

    @Column(name = "season_number", nullable = false)
    private Integer seasonNumber;

    @Column(name = "title")
    private String title;

    @Column(name = "poster_url")
    private String posterUrl;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(name = "episode_count")
    private Integer episodeCount;

    @Column(name = "tmdb_score")
    private Double tmdbScore;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Media getMedia() { return media; }
    public void setMedia(Media media) { this.media = media; }
    public Integer getSeasonNumber() { return seasonNumber; }
    public void setSeasonNumber(Integer seasonNumber) { this.seasonNumber = seasonNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPosterUrl() { return posterUrl; }
    public void setPosterUrl(String posterUrl) { this.posterUrl = posterUrl; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public void setReleaseDate(LocalDate releaseDate) { this.releaseDate = releaseDate; }
    public Integer getEpisodeCount() { return episodeCount; }
    public void setEpisodeCount(Integer episodeCount) { this.episodeCount = episodeCount; }
    public Double getTmdbScore() { return tmdbScore; }
    public void setTmdbScore(Double tmdbScore) { this.tmdbScore = tmdbScore; }
}
