import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';

export interface UserProfile {
  id: string;
  username: string;
  displayName: string;
  avatarUrl: string;
  bio: string;
  isPrivate: boolean;
  followersCount: number;
  followingCount: number;
  isFollowing: boolean;
  joinedAt: string;
}

export interface UserStats {
  moviesWatched: number;
  moviesMinutes: number;
  tvShowsWatched: number;
  tvShowsMinutes: number;
  episodesWatched: number;
}

export interface Activity {
  id: string;
  type: string;
  mediaId: string;
  mediaType: string;
  mediaTitle: string;
  mediaPoster: string;
  rating?: number;
  createdAt: string;
}

export interface CustomList {
  id: string;
  name: string;
  slug: string;
  description: string;
  itemCount: number;
  isPublic: boolean;
}

export interface ListItem {
  id: string;
  mediaId: string;
  mediaType: string;
  mediaTitle: string;
  mediaPoster: string;
  addedAt: string;
}

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private http = inject(HttpClient);
  private apiUrl = '/api/v1';

  getProfile(username: string): Observable<UserProfile> {
    return this.http.get<any>(`${this.apiUrl}/users/${username}`).pipe(
      map(res => ({
        id: res.id || '',
        username: res.username,
        displayName: res.displayName || res.username,
        avatarUrl: res.avatarUrl || '',
        bio: res.bio || '',
        isPrivate: res.privacyLevel === 'PRIVATE',
        privacyLevel: res.privacyLevel,
        followersCount: res.followersCount || 0,
        followingCount: res.followingCount || 0,
        isFollowing: !!res.isFollowing,
        joinedAt: res.joinedAt || ''
      }))
    );
  }

  searchUsers(query: string): Observable<UserProfile[]> {
    return this.http.get<UserProfile[]>(`${this.apiUrl}/users/search?q=${query}`);
  }

  getStats(username: string): Observable<UserStats> {
    return this.http.get<any>(`${this.apiUrl}/users/${username}/stats`).pipe(
      map(res => ({
        moviesWatched: res.totalMovies || res.moviesWatched || 0,
        moviesMinutes: res.movieRuntimeMinutes || res.moviesMinutes || 0,
        tvShowsWatched: res.totalTvShows || res.tvShowsWatched || 0,
        tvShowsMinutes: res.tvRuntimeMinutes || res.tvShowsMinutes || 0,
        episodesWatched: res.totalTvEpisodes || res.episodesWatched || 0
      }))
    );
  }

  followUser(username: string): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/users/${username}/follow`, {});
  }

  unfollowUser(username: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/users/${username}/follow`);
  }

  getActivity(username: string): Observable<Activity[]> {
    return this.http.get<any[]>(`${this.apiUrl}/users/${username}/activity`).pipe(
      map(items => (items || []).map(item => ({
        id: item.id,
        type: item.mediaType,
        mediaId: item.mediaId,
        mediaType: item.mediaType,
        mediaTitle: item.mediaTitle,
        mediaPoster: item.mediaPosterUrl,
        createdAt: item.watchedAt
      })))
    );
  }

  getFavorites(username: string): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/users/${username}/favorites`).pipe(
      map(items => (items || []).map(item => ({
        id: item.id,
        mediaId: item.media?.id || item.mediaId,
        mediaTitle: item.media?.title || item.mediaTitle,
        mediaPoster: item.media?.posterUrl || item.mediaPosterUrl,
        addedAt: item.createdAt || item.addedAt
      })))
    );
  }

  getCustomLists(username: string): Observable<CustomList[]> {
    return this.http.get<CustomList[]>(`${this.apiUrl}/users/${username}/lists`);
  }

  getListDetails(username: string, slug: string): Observable<CustomList> {
    return this.http.get<CustomList>(`${this.apiUrl}/users/${username}/lists/${slug}`);
  }

  getListItems(username: string, slug: string): Observable<ListItem[]> {
    return this.http.get<ListItem[]>(`${this.apiUrl}/users/${username}/lists/${slug}/items`);
  }
}
