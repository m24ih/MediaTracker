import { Component, inject, OnInit, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MediaService, WatchHistoryItem } from '../../core/media.service';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-statistics',
  standalone: true,
  imports: [CommonModule, SidebarComponent, RouterLink, IconComponent],
  templateUrl: './statistics.component.html',
  styleUrl: './statistics.component.scss'
})
export class StatisticsComponent implements OnInit {
  private mediaService = inject(MediaService);

  isLoading = signal(true);
  history = signal<WatchHistoryItem[]>([]);

  totalItems = computed(() => this.history().length);

  // Computed metrics
  movieCount = computed(() => {
    const movies = this.history().filter(h => h.mediaType === 'MOVIE');
    const unique = new Set(movies.map(m => m.mediaId));
    return unique.size;
  });

  episodeCount = computed(() => {
    return this.history().filter(h => h.mediaType === 'TV').length;
  });

  tvShowCount = computed(() => {
    const shows = this.history().filter(h => h.mediaType === 'TV');
    const unique = new Set(shows.map(s => s.mediaId));
    return unique.size;
  });

  totalEstimatedMinutes = computed(() => {
    // Standard approximation: 115m per movie, 45m per TV episode
    const movieMinutes = this.movieCount() * 115;
    const tvMinutes = this.episodeCount() * 45;
    return movieMinutes + tvMinutes;
  });

  totalDays = computed(() => {
    return (this.totalEstimatedMinutes() / (60 * 24)).toFixed(1);
  });

  totalHours = computed(() => {
    return Math.floor(this.totalEstimatedMinutes() / 60);
  });

  recentWatches = computed(() => {
    return [...this.history()]
      .sort((a, b) => new Date(b.watchedAt).getTime() - new Date(a.watchedAt).getTime())
      .slice(0, 8);
  });

  // Monthly breakdown for current/past months
  monthlyBreakdown = computed(() => {
    const monthsMap = new Map<string, number>();
    for (const item of this.history()) {
      if (!item.watchedAt) continue;
      const date = new Date(item.watchedAt);
      const key = date.toLocaleString('tr-TR', { month: 'short', year: '2-digit' });
      monthsMap.set(key, (monthsMap.get(key) || 0) + 1);
    }
    const result = Array.from(monthsMap.entries()).map(([month, count]) => ({ month, count }));
    return result.slice(-6);
  });

  ngOnInit() {
    this.mediaService.getHistory().subscribe({
      next: (data) => {
        this.history.set(data);
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load history for stats', err);
        this.isLoading.set(false);
      }
    });
  }
}
