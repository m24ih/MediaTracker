package com.media.tracker.controller;

import com.media.tracker.repository.MediaSeasonRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    private final MediaSeasonRepository repo;
    public TestController(MediaSeasonRepository repo) { this.repo = repo; }
    
    @GetMapping("/api/test-seasons")
    public Object test() {
        return repo.findAll();
    }
}
