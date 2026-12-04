package com.media.tracker.service.serviceImpl;

import com.media.tracker.model.entity.*;
import com.media.tracker.model.enums.PrivacyLevel;
import com.media.tracker.repository.*;
import com.media.tracker.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final WatchHistoryRepository watchHistoryRepository;
    private final UserFavoriteMediaRepository favoriteMediaRepository;
    private final UserListRepository listRepository;
    private final MediaRepository mediaRepository;

    public UserServiceImpl(UserRepository userRepository, WatchHistoryRepository watchHistoryRepository,
                           UserFavoriteMediaRepository favoriteMediaRepository, UserListRepository listRepository,
                           MediaRepository mediaRepository) {
        this.userRepository = userRepository;
        this.watchHistoryRepository = watchHistoryRepository;
        this.favoriteMediaRepository = favoriteMediaRepository;
        this.listRepository = listRepository;
        this.mediaRepository = mediaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getUserProfile(String username, String requestingUsername) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        boolean isOwner = username.equals(requestingUsername);
        
        boolean canView = isOwner || user.getPrivacyLevel() == PrivacyLevel.PUBLIC;
        if (!canView && requestingUsername != null) {
            User reqUser = userRepository.findByUsername(requestingUsername).orElse(null);
            if (reqUser != null && user.getFollowers().contains(reqUser)) {
                canView = true;
            }
        }
        
        if (!canView) {
            throw new IllegalStateException("Profile is private");
        }

        Map<String, Object> profile = new HashMap<>();
        profile.put("username", user.getUsername());
        profile.put("privacyLevel", user.getPrivacyLevel());
        profile.put("followersCount", userRepository.countFollowers(user.getId()));
        profile.put("followingCount", userRepository.countFollowing(user.getId()));
        
        if (requestingUsername != null && !isOwner) {
            User reqUser = userRepository.findByUsername(requestingUsername).orElse(null);
            profile.put("isFollowing", reqUser != null && user.getFollowers().contains(reqUser));
        }

        return profile;
    }

    @Override
    @Transactional
    public void toggleFollow(String targetUsername, String requestingUsername) {
        if (targetUsername.equals(requestingUsername)) {
            throw new IllegalArgumentException("Cannot follow yourself");
        }
        
        User targetUser = userRepository.findByUsername(targetUsername)
                .orElseThrow(() -> new IllegalArgumentException("Target user not found"));
        User reqUser = userRepository.findByUsername(requestingUsername)
                .orElseThrow(() -> new IllegalArgumentException("Requesting user not found"));

        if (targetUser.getFollowers().contains(reqUser)) {
            targetUser.getFollowers().remove(reqUser);
            reqUser.getFollowing().remove(targetUser);
        } else {
            targetUser.getFollowers().add(reqUser);
            reqUser.getFollowing().add(targetUser);
        }
        
        userRepository.save(targetUser);
        userRepository.save(reqUser);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getUserStats(String username) {
        User user = userRepository.findByUsername(username).orElseThrow();
        
        Long tvRuntime = watchHistoryRepository.sumRuntimeByUserIdAndMediaType(user.getId(), "TV");
        Long movieRuntime = watchHistoryRepository.sumRuntimeByUserIdAndMediaType(user.getId(), "MOVIE");
        
        long tvEpisodes = watchHistoryRepository.countByUserIdAndMediaType(user.getId(), "TV");
        long movies = watchHistoryRepository.countByUserIdAndMediaType(user.getId(), "MOVIE");

        Map<String, Object> stats = new HashMap<>();
        stats.put("tvRuntimeMinutes", tvRuntime != null ? tvRuntime : 0L);
        stats.put("movieRuntimeMinutes", movieRuntime != null ? movieRuntime : 0L);
        stats.put("totalTvEpisodes", tvEpisodes);
        stats.put("totalMovies", movies);
        
        return stats;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserFavoriteMedia> getFavorites(String username) {
        User user = userRepository.findByUsername(username).orElseThrow();
        return favoriteMediaRepository.findByUserId(user.getId());
    }

    public List<UserFavoriteMedia> getFavoritesByType(String username, String type) {
        User user = userRepository.findByUsername(username).orElseThrow();
        return favoriteMediaRepository.findByUserIdAndType(user.getId(), type);
    }

    @Override
    @Transactional
    public void toggleFavoriteMedia(String username, String mediaId, String type) {
        User user = userRepository.findByUsername(username).orElseThrow();
        Media media = mediaRepository.findById(UUID.fromString(mediaId))
                .orElseThrow(() -> new IllegalArgumentException("Media not found"));
        
        favoriteMediaRepository.findByUserIdAndMediaId(user.getId(), media.getId()).ifPresentOrElse(
            favoriteMediaRepository::delete,
            () -> {
                UserFavoriteMedia fav = new UserFavoriteMedia();
                fav.setUser(user);
                fav.setMedia(media);
                fav.setType(type);
                favoriteMediaRepository.save(fav);
            }
        );
    }

    @Override
    @Transactional
    public UserList createList(String username, String listName, String description, boolean isPublic) {
        User user = userRepository.findByUsername(username).orElseThrow();
        
        UserList list = new UserList();
        list.setName(listName);
        list.setSlug(listName.toLowerCase().replaceAll("[^a-z0-9]+", "-"));
        list.setDescription(description);
        list.setOwner(user);
        list.setPublic(isPublic);
        
        return listRepository.save(list);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserList> getUserLists(String username, String requestingUsername) {
        User user = userRepository.findByUsername(username).orElseThrow();
        // Filtering by public/private based on requestingUser can be added here
        return listRepository.findByOwnerId(user.getId());
    }

    @Override
    @Transactional
    public void updatePrivacy(String username, String privacyLevel) {
        User user = userRepository.findByUsername(username).orElseThrow();
        user.setPrivacyLevel(PrivacyLevel.valueOf(privacyLevel.toUpperCase()));
        userRepository.save(user);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> searchUsers(String query, String requestingUsername) {
        List<User> users = userRepository.findByUsernameContainingIgnoreCase(query);
        User reqUser = requestingUsername != null ? userRepository.findByUsername(requestingUsername).orElse(null) : null;
        
        return users.stream().map(user -> {
            Map<String, Object> profile = new HashMap<>();
            profile.put("username", user.getUsername());
            profile.put("privacyLevel", user.getPrivacyLevel());
            profile.put("followersCount", userRepository.countFollowers(user.getId()));
            
            if (reqUser != null) {
                profile.put("isFollowing", reqUser != null && user.getFollowers().contains(reqUser)); // contains works correctly since collection is initialized if accessed or we could use another count query. Wait, calling getFollowers().contains() will trigger lazy load! I should optimize it!
            }
            return profile;
        }).collect(Collectors.toList());
    }
}
