package com.media.tracker.repository;

import com.media.tracker.model.entity.MediaEpisode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MediaEpisodeRepository extends JpaRepository<MediaEpisode, UUID> {
    List<MediaEpisode> findBySeasonIdOrderByEpisodeNumberAsc(UUID seasonId);
}
