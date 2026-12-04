package com.media.tracker.repository;

import com.media.tracker.model.entity.MediaSeason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MediaSeasonRepository extends JpaRepository<MediaSeason, UUID> {
    List<MediaSeason> findByMediaIdOrderBySeasonNumberAsc(UUID mediaId);
}
