package com.media.tracker.repository;

import com.media.tracker.model.entity.UserList;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserListRepository extends JpaRepository<UserList, UUID> {
    List<UserList> findByOwnerId(UUID ownerId);
    Optional<UserList> findByOwnerUsernameAndSlug(String username, String slug);
}
