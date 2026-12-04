package com.media.tracker.repository;

import com.media.tracker.model.entity.ListFavorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ListFavoriteRepository extends JpaRepository<ListFavorite, UUID> {
    List<ListFavorite> findByUserId(UUID userId);
    Optional<ListFavorite> findByUserIdAndListId(UUID userId, UUID listId);
}
