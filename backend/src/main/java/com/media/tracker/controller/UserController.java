package com.media.tracker.controller;

import com.media.tracker.model.entity.UserFavoriteMedia;
import com.media.tracker.model.entity.UserList;
import com.media.tracker.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final com.media.tracker.service.MediaService mediaService;

    public UserController(UserService userService, com.media.tracker.service.MediaService mediaService) {
        this.userService = userService;
        this.mediaService = mediaService;
    }

    @GetMapping("/search")
    public ResponseEntity<List<Map<String, Object>>> searchUsers(@RequestParam("q") String query, Authentication authentication) {
        String requestingUser = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(userService.searchUsers(query, requestingUser));
    }

    @GetMapping("/{username}/activity")
    public ResponseEntity<List<com.media.tracker.dto.WatchHistoryDto>> getActivity(@PathVariable String username) {
        return ResponseEntity.ok(mediaService.getRecentActivityForUser(username));
    }

    @GetMapping("/{username}")
    public ResponseEntity<Map<String, Object>> getProfile(@PathVariable String username, Authentication authentication) {
        String requestingUser = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(userService.getUserProfile(username, requestingUser));
    }

    @GetMapping("/{username}/stats")
    public ResponseEntity<Map<String, Object>> getStats(@PathVariable String username) {
        return ResponseEntity.ok(userService.getUserStats(username));
    }

    @PostMapping("/{username}/follow")
    public ResponseEntity<Void> toggleFollow(@PathVariable String username, Authentication authentication) {
        if (authentication == null) return ResponseEntity.status(401).build();
        userService.toggleFollow(username, authentication.getName());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/favorites")
    public ResponseEntity<List<UserFavoriteMedia>> getFavorites(@PathVariable String username, @RequestParam(required = false) String type) {
        if (type != null) {
            return ResponseEntity.ok(((com.media.tracker.service.serviceImpl.UserServiceImpl)userService).getFavoritesByType(username, type));
        }
        return ResponseEntity.ok(userService.getFavorites(username));
    }

    @PostMapping("/{username}/favorites/{mediaId}")
    public ResponseEntity<Void> toggleFavorite(@PathVariable String username, @PathVariable String mediaId, @RequestParam String type, Authentication authentication) {
        if (authentication == null || !authentication.getName().equals(username)) return ResponseEntity.status(401).build();
        userService.toggleFavoriteMedia(username, mediaId, type);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/lists")
    public ResponseEntity<List<UserList>> getUserLists(@PathVariable String username, Authentication authentication) {
        String requestingUser = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(userService.getUserLists(username, requestingUser));
    }

    @PostMapping("/{username}/lists")
    public ResponseEntity<UserList> createList(@PathVariable String username, @RequestBody Map<String, Object> payload, Authentication authentication) {
        if (authentication == null || !authentication.getName().equals(username)) return ResponseEntity.status(401).build();
        
        String name = (String) payload.get("name");
        String description = (String) payload.get("description");
        boolean isPublic = payload.containsKey("isPublic") ? (Boolean) payload.get("isPublic") : true;
        
        return ResponseEntity.ok(userService.createList(username, name, description, isPublic));
    }

    @PutMapping("/{username}/privacy")
    public ResponseEntity<Void> updatePrivacy(@PathVariable String username, @RequestBody Map<String, String> payload, Authentication authentication) {
        if (authentication == null || !authentication.getName().equals(username)) return ResponseEntity.status(401).build();
        
        String privacyLevel = payload.get("privacyLevel");
        if (privacyLevel == null || (!privacyLevel.equalsIgnoreCase("PUBLIC") && !privacyLevel.equalsIgnoreCase("PRIVATE"))) {
            return ResponseEntity.badRequest().build();
        }
        
        userService.updatePrivacy(username, privacyLevel);
        return ResponseEntity.ok().build();
    }
}
