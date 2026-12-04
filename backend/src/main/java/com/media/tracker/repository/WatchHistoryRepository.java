package com.media.tracker.repository;

import com.media.tracker.model.entity.WatchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;

public interface WatchHistoryRepository extends JpaRepository<WatchHistory, UUID> {

    @Query("SELECT w FROM WatchHistory w JOIN FETCH w.media WHERE w.user.id = :userId")
    List<WatchHistory> findByUserId(@Param("userId") UUID userId);

    @Query("SELECT w FROM WatchHistory w JOIN FETCH w.media WHERE w.user.id = :userId ORDER BY w.watchedAt DESC")
    List<WatchHistory> findByUserIdOrderByWatchedAtDesc(@Param("userId") UUID userId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT w FROM WatchHistory w JOIN FETCH w.media JOIN FETCH w.user u WHERE u IN (SELECT f FROM User us JOIN us.following f WHERE us.id = :userId) ORDER BY w.watchedAt DESC")
    List<WatchHistory> findFriendActivity(@Param("userId") UUID userId);

    @Query("SELECT COUNT(w) FROM WatchHistory w WHERE w.user.id = :userId AND w.media.type = :type")
    long countByUserIdAndMediaType(@Param("userId") UUID userId, @Param("type") String type);

    @Query("SELECT SUM(w.media.runtime) FROM WatchHistory w WHERE w.user.id = :userId AND w.media.type = :type")
    Long sumRuntimeByUserIdAndMediaType(@Param("userId") UUID userId, @Param("type") String type);

    boolean existsByUserIdAndMediaId(UUID userId, UUID mediaId);
    
    Optional<WatchHistory> findByUserIdAndMediaId(UUID userId, UUID mediaId);
    
    void deleteByImportBatchIdAndUserId(String importBatchId, UUID userId);
    
    @Query("SELECT w.importBatchId, COUNT(w) FROM WatchHistory w WHERE w.user.id = :userId AND w.importBatchId IS NOT NULL GROUP BY w.importBatchId")
    List<Object[]> findImportBatchesByUserId(@Param("userId") UUID userId);

    @Query("SELECT w.episode.id FROM WatchHistory w WHERE w.user.id = :userId AND w.episode.season.id = :seasonId AND w.episode IS NOT NULL")
    Set<UUID> findWatchedEpisodeIdsByUserIdAndSeasonId(@Param("userId") UUID userId, @Param("seasonId") UUID seasonId);

    boolean existsByUserIdAndEpisodeId(UUID userId, UUID episodeId);

    Optional<WatchHistory> findByUserIdAndEpisodeId(UUID userId, UUID episodeId);
}
