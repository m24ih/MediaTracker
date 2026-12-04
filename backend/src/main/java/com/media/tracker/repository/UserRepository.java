package com.media.tracker.repository;

import com.media.tracker.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    Optional<User> findByExternalApiKey(String externalApiKey);
    
    java.util.List<User> findByUsernameContainingIgnoreCase(String query);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(f) FROM User u JOIN u.followers f WHERE u.id = :userId")
    long countFollowers(@org.springframework.data.repository.query.Param("userId") UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM User u JOIN u.followers f WHERE f.id = :userId")
    long countFollowing(@org.springframework.data.repository.query.Param("userId") UUID userId);
}
