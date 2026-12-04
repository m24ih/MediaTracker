package com.media.tracker.model.entity;

import com.media.tracker.util.converter.AesEncryptorConverter;
import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
public class User implements UserDetails {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Convert(converter = AesEncryptorConverter.class)
    @Column(name = "external_api_key")
    private String externalApiKey;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles;

    @Enumerated(EnumType.STRING)
    @Column(name = "privacy_level", columnDefinition = "varchar(255) default 'PUBLIC' not null")
    private com.media.tracker.model.enums.PrivacyLevel privacyLevel = com.media.tracker.model.enums.PrivacyLevel.PRIVATE;

    @ManyToMany
    @JoinTable(
        name = "user_followers",
        joinColumns = @JoinColumn(name = "followed_id"),
        inverseJoinColumns = @JoinColumn(name = "follower_id")
    )
    private java.util.Set<User> followers = new java.util.HashSet<>();

    @ManyToMany(mappedBy = "followers")
    private java.util.Set<User> following = new java.util.HashSet<>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
                .collect(Collectors.toList());
    }

    public UUID getId() { return id; }
    public String getExternalApiKey() { return externalApiKey; }

    @Override public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    
    @Override public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    
    public void setExternalApiKey(String externalApiKey) { this.externalApiKey = externalApiKey; }
    
    public Set<Role> getRoles() { return roles; }
    public void setRoles(Set<Role> roles) { this.roles = roles; }

    public com.media.tracker.model.enums.PrivacyLevel getPrivacyLevel() { return privacyLevel; }
    public void setPrivacyLevel(com.media.tracker.model.enums.PrivacyLevel privacyLevel) { this.privacyLevel = privacyLevel; }

    public java.util.Set<User> getFollowers() { return followers; }
    public void setFollowers(java.util.Set<User> followers) { this.followers = followers; }

    public java.util.Set<User> getFollowing() { return following; }
    public void setFollowing(java.util.Set<User> following) { this.following = following; }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
