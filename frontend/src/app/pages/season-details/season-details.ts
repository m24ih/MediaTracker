import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { MediaService } from '../../core/media.service';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-season-details',
  standalone: true,
  imports: [CommonModule, RouterModule, SidebarComponent, IconComponent],
  templateUrl: './season-details.html',
  styleUrl: './season-details.scss',
})
export class SeasonDetails implements OnInit {
  private route = inject(ActivatedRoute);
  private mediaService = inject(MediaService);

  slug = signal<string | null>(null);
  seasonNumber = signal<number | null>(null);
  
  media = signal<any>(null);
  season = signal<any>(null);
  episodes = signal<any[]>([]);
  isLoading = signal(true);

  ngOnInit() {
    this.route.paramMap.subscribe(params => {
      const slug = params.get('slug');
      const sNum = params.get('seasonNumber');
      if (slug && sNum) {
        this.slug.set(slug);
        this.seasonNumber.set(parseInt(sNum, 10));
        this.loadSeasonDetails(slug, parseInt(sNum, 10));
      }
    });
  }

  loadSeasonDetails(slug: string, sNum: number) {
    this.isLoading.set(true);
    
    this.mediaService.getMedia(slug).subscribe({
      next: (mediaData) => {
        this.media.set(mediaData);
      }
    });

    this.mediaService.getSeasonDetails(slug, sNum).subscribe({
      next: (seasonData) => {
        this.season.set(seasonData);
        this.episodes.set(seasonData.episodes || []);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
      }
    });
  }

  trackEpisode(episodeId: string) {
    this.episodes.update(eps => 
      eps.map(ep => ep.id === episodeId ? { ...ep, watched: !ep.watched } : ep)
    );
  }
}
