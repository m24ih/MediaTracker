package com.media.tracker.repository;

import com.media.tracker.model.entity.UserListItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserListItemRepository extends JpaRepository<UserListItem, UUID> {
    List<UserListItem> findByListIdOrderBySortOrderAsc(UUID listId);
}
