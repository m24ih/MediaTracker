import { Component, OnInit, inject, signal } from '@angular/core';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';
import { MediaService, WatchHistoryItem } from '../../core/media.service';
import { DatePipe, CommonModule } from '@angular/common';

interface SeasonGroup {
  seasonNumber: number;
  expanded?: boolean;
  episodes: WatchHistoryItem[];
}

interface GroupedHistory {
  type: 'MOVIE' | 'TV';
  id: string;
  mediaTitle: string;
  mediaId: string;
  watchedAt?: string;
  seasons?: SeasonGroup[];
  expanded?: boolean;
}

@Component({
  selector: 'app-history',
  standalone: true,
  imports: [SidebarComponent, IconComponent, DatePipe, CommonModule],
  templateUrl: './history.component.html',
  styleUrl: './history.component.scss'
})
export class HistoryComponent implements OnInit {
  private mediaService = inject(MediaService);
  
  groupedHistory = signal<GroupedHistory[]>([]);
  isLoading = signal(true);

  ngOnInit() {
    this.fetchHistory();
  }

  fetchHistory() {
    this.isLoading.set(true);
    this.mediaService.getHistory().subscribe(data => {
      this.processHistory(data);
      this.isLoading.set(false);
    });
  }

  processHistory(data: WatchHistoryItem[]) {
    const groups: GroupedHistory[] = [];
    const tvMap = new Map<string, GroupedHistory>();

    for (const item of data) {
      if (item.mediaType === 'TV') {
        if (!tvMap.has(item.mediaId)) {
          const tvGroup: GroupedHistory = {
            type: 'TV',
            id: item.mediaId,
            mediaTitle: item.mediaTitle,
            mediaId: item.mediaId,
            seasons: [],
            expanded: false
          };
          tvMap.set(item.mediaId, tvGroup);
          groups.push(tvGroup);
        }
        
        const tvGroup = tvMap.get(item.mediaId)!;
        
        if (!item.seasonNumber && !item.episodeNumber) {
          continue;
        }
        
        let season = tvGroup.seasons!.find(s => s.seasonNumber === item.seasonNumber);
        
        if (!season) {
          season = { seasonNumber: item.seasonNumber || 0, episodes: [], expanded: false };
          tvGroup.seasons!.push(season);
        }
        
        season.episodes.push(item);
      } else {
        groups.push({
          type: 'MOVIE',
          id: item.id,
          mediaTitle: item.mediaTitle,
          mediaId: item.mediaId,
          watchedAt: item.watchedAt
        });
      }
    }

    for (const group of tvMap.values()) {
      group.seasons!.sort((a, b) => a.seasonNumber - b.seasonNumber);
      for (const season of group.seasons!) {
        season.episodes.sort((a, b) => (a.episodeNumber || 0) - (b.episodeNumber || 0));
      }
    }

    this.groupedHistory.set(groups);
  }

  toggleGroup(group: GroupedHistory) {
    if (group.type === 'TV') {
      group.expanded = !group.expanded;
    }
  }

  toggleSeason(season: SeasonGroup) {
    season.expanded = !season.expanded;
  }

  removeMovie(historyId: string) {
    this.mediaService.removeHistoryItem(historyId).subscribe(() => {
      this.fetchHistory();
    });
  }

  removeEpisode(historyId: string) {
    this.mediaService.removeHistoryItem(historyId).subscribe(() => {
      this.fetchHistory();
    });
  }
}
