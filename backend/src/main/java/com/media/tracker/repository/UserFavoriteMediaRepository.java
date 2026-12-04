package com.media.tracker.repository;

import com.media.tracker.model.entity.UserFavoriteMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserFavoriteMediaRepository extends JpaRepository<UserFavoriteMedia, UUID> {
    
    @org.springframework.data.jpa.repository.Query("SELECT f FROM UserFavoriteMedia f JOIN FETCH f.media WHERE f.user.id = :userId")
    List<UserFavoriteMedia> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT f FROM UserFavoriteMedia f JOIN FETCH f.media WHERE f.user.id = :userId AND f.media.type = :type")
    List<UserFavoriteMedia> findByUserIdAndType(@org.springframework.data.repository.query.Param("userId") UUID userId, @org.springframework.data.repository.query.Param("type") String type);
    
    Optional<UserFavoriteMedia> findByUserIdAndMediaId(UUID userId, UUID mediaId);
}
