import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MediaService } from '../../core/media.service';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-media-details',
  standalone: true,
  imports: [CommonModule, RouterModule, SidebarComponent, IconComponent],
  templateUrl: './media-details.component.html',
  styleUrl: './media-details.component.scss'
})
export class MediaDetailsComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private mediaService = inject(MediaService);

  mediaId = signal<string | null>(null);
  media = signal<any>(null);
  isLoading = signal(true);

  // Mock seasons if none from backend
  seasons: any[] = [
    { number: 1, date: '2005-04-27', score: 8.0, watched: 6, total: 6 },
    { number: 2, date: '2006-05-12', score: 7.0, watched: 22, total: 22 },
    { number: 3, date: '2007-09-06', score: 7.0, watched: 23, total: 23 },
    { number: 4, date: '2008-12-30', score: 8.0, watched: 14, total: 14 },
    { number: 5, date: '2009-06-06', score: 8.0, watched: 26, total: 26 },
    { number: 6, date: '2010-06-06', score: null, watched: 1, total: 24 },
  ];

  recommendations = [
    'Less than Perfect', 'Superstore', 'Better Off Ted', 'Parks and Recreation',
    'Silicon Valley', 'Community', 'Arrested Development'
  ];

  ngOnInit() {
    this.route.paramMap.subscribe(params => {
      const id = params.get('id');
      if (id) {
        this.mediaId.set(id);
        this.loadMedia(id);
      }
    });
  }

  get totalWatched() {
    return this.seasons.reduce((sum, s) => sum + (s.watched || 0), 0);
  }
  
  get totalEpisodes() {
    return this.seasons.reduce((sum, s) => sum + (s.total || 0), 0);
  }

  get progressPercent() {
    if (this.totalEpisodes === 0) return 0;
    return Math.round((this.totalWatched / this.totalEpisodes) * 100);
  }

  private loadMedia(id: string) {
    this.isLoading.set(true);
    this.mediaService.getMedia(id).subscribe({
      next: (data) => {
        this.media.set(data);
        if (data.seasons && data.seasons.length > 0) {
          this.seasons = data.seasons;
        }
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Error fetching media details:', err);
        this.isLoading.set(false);
      }
    });
  }
}
