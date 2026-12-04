package com.media.tracker.service;

import com.media.tracker.model.entity.User;
import com.media.tracker.model.entity.UserList;
import com.media.tracker.model.entity.UserFavoriteMedia;

import java.util.List;
import java.util.Map;

public interface UserService {
    
    Map<String, Object> getUserProfile(String username, String requestingUsername);
    
    void toggleFollow(String targetUsername, String requestingUsername);
    
    Map<String, Object> getUserStats(String username);
    
    List<UserFavoriteMedia> getFavorites(String username);
    
    void toggleFavoriteMedia(String username, String mediaId, String type);
    
    UserList createList(String username, String listName, String description, boolean isPublic);
    
    List<UserList> getUserLists(String username, String requestingUsername);
    
    void updatePrivacy(String username, String privacyLevel);
    
    List<Map<String, Object>> searchUsers(String query, String requestingUsername);
}
