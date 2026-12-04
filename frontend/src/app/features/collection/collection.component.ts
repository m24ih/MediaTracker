import { Component, inject, OnInit, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MediaService, WatchHistoryItem } from '../../core/media.service';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-collection',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent, RouterLink, IconComponent],
  templateUrl: './collection.component.html',
  styleUrl: './collection.component.scss'
})
export class CollectionComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private mediaService = inject(MediaService);

  mediaType = signal<'MOVIE' | 'TV'>('MOVIE');
  isLoading = signal(true);
  searchQuery = signal('');
  sortBy = signal<'recent' | 'title'>('recent');
  
  watched = signal<WatchHistoryItem[]>([]);

  filteredWatched = computed(() => {
    let items = [...this.watched()];
    const query = this.searchQuery().trim().toLowerCase();
    if (query) {
      items = items.filter(item => item.mediaTitle?.toLowerCase().includes(query));
    }
    if (this.sortBy() === 'title') {
      items.sort((a, b) => (a.mediaTitle || '').localeCompare(b.mediaTitle || ''));
    } else {
      items.sort((a, b) => new Date(b.watchedAt).getTime() - new Date(a.watchedAt).getTime());
    }
    return items;
  });

  ngOnInit() {
    this.route.data.subscribe(data => {
      if (data['type']) {
        this.mediaType.set(data['type']);
        this.loadCollection();
      }
    });
  }

  loadCollection() {
    this.isLoading.set(true);
    this.mediaService.getHistory().subscribe({
      next: (history) => {
        const filtered = history.filter(item => item.mediaType === this.mediaType());
        
        // Group by mediaId to avoid showing duplicate entries for TV shows
        const uniqueMedia = new Map<string, WatchHistoryItem>();
        for (const item of filtered) {
          if (!uniqueMedia.has(item.mediaId)) {
            uniqueMedia.set(item.mediaId, item);
          }
        }
        
        this.watched.set(Array.from(uniqueMedia.values()));
        this.isLoading.set(false);
      },
      error: (err) => {
        console.error('Failed to load collection', err);
        this.isLoading.set(false);
      }
    });
  }
}
