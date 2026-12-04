import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface MediaItem {
  id: string;
  title: string;
  externalId: string;
  type: 'MOVIE' | 'TV' | string;
  posterUrl?: string;
  slug?: string;
  overview?: string;
  runtime?: number;
  seasons?: any[];
}

export interface WatchHistoryItem {
  id: string;
  mediaId: string;
  mediaTitle: string;
  mediaType: string;
  mediaPosterUrl?: string;
  mediaSlug?: string;
  watchedAt: string;
  seasonNumber?: number;
  episodeNumber?: number;
  episodeTitle?: string;
  username?: string;
}

export interface UserStats {
  movies: number;
  tvEpisodes: number;
  total: number;
}

@Injectable({
  providedIn: 'root'
})
export class MediaService {
  private apiUrl = '/api/v1/media';

  constructor(private http: HttpClient) {}

  getAllMedia(): Observable<MediaItem[]> {
    return this.http.get<MediaItem[]>(this.apiUrl);
  }

  searchMedia(q: string): Observable<MediaItem[]> {
    return this.http.get<MediaItem[]>(`${this.apiUrl}/search?q=${q}`);
  }

  getMedia(idOrSlug: string): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/${idOrSlug}`);
  }
  
  getSeasonDetails(idOrSlug: string, seasonNumber: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/${idOrSlug}/season/${seasonNumber}`);
  }

  getHistory(): Observable<WatchHistoryItem[]> {
    return this.http.get<WatchHistoryItem[]>(`${this.apiUrl}/history`);
  }

  getStats(): Observable<{movies: number, tvEpisodes: number, total: number}> {
    return this.http.get<{movies: number, tvEpisodes: number, total: number}>(`${this.apiUrl}/stats`);
  }

  getFriendActivity(): Observable<WatchHistoryItem[]> {
    return this.http.get<WatchHistoryItem[]>(`${this.apiUrl}/activity/friends`);
  }

  addToWatchlist(mediaId: string): Observable<WatchHistoryItem> {
    return this.http.post<WatchHistoryItem>(`${this.apiUrl}/${mediaId}/watchlist`, {});
  }

  removeFromWatchlist(mediaId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${mediaId}/watchlist`);
  }

  removeHistoryItem(historyId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/history/${historyId}`);
  }

  trackEpisode(mediaId: string, episodeId: string): Observable<WatchHistoryItem> {
    return this.http.post<WatchHistoryItem>(`${this.apiUrl}/${mediaId}/episode/${episodeId}/watch`, {});
  }
}
