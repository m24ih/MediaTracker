import { Component, OnInit, inject, signal } from '@angular/core';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';
import { MediaService, MediaItem, WatchHistoryItem } from '../../core/media.service';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [SidebarComponent, IconComponent, DatePipe, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private mediaService = inject(MediaService);

  stats = signal<any>(null);
  recentHistory = signal<WatchHistoryItem[]>([]);
  friendActivity = signal<WatchHistoryItem[]>([]);
  allMedia = signal<MediaItem[]>([]);
  
  isLoadingHistory = signal(true);
  isLoadingFriends = signal(true);
  isLoadingMedia = signal(true);

  ngOnInit() {
    this.mediaService.getStats().subscribe(data => this.stats.set(data));
    
    this.mediaService.getHistory().subscribe(data => {
      this.recentHistory.set(data.slice(0, 6));
      this.isLoadingHistory.set(false);
    });

    this.mediaService.getFriendActivity().subscribe(data => {
      this.friendActivity.set(data.slice(0, 10));
      this.isLoadingFriends.set(false);
    });

    this.mediaService.getAllMedia().subscribe(data => {
      this.allMedia.set(data);
      this.isLoadingMedia.set(false);
    });
  }

  addToWatchlist(id: string) {
    this.mediaService.addToWatchlist(id).subscribe(() => {
      this.ngOnInit();
    });
  }
}
