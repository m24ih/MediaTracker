import { Component, inject, signal } from '@angular/core';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';
import { MediaService, MediaItem } from '../../core/media.service';
import { UserService, UserProfile } from '../../core/services/user.service';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-discover',
  standalone: true,
  imports: [SidebarComponent, IconComponent, FormsModule, RouterLink],
  templateUrl: './discover.component.html',
  styleUrl: './discover.component.scss'
})
export class DiscoverComponent {
  private mediaService = inject(MediaService);
  private userService = inject(UserService);

  searchQuery = '';
  searchType: 'media' | 'users' = 'media';
  
  mediaResults = signal<MediaItem[]>([]);
  userResults = signal<UserProfile[]>([]);
  isLoading = signal(true);
  
  private searchTimeout: any;

  constructor() {
    this.fetchAll();
  }

  setSearchType(type: 'media' | 'users') {
    this.searchType = type;
    this.searchQuery = '';
    if (type === 'media') {
      this.fetchAll();
    } else {
      this.userResults.set([]);
      this.isLoading.set(false);
    }
  }

  fetchAll() {
    this.isLoading.set(true);
    this.mediaService.getAllMedia().subscribe(data => {
      this.mediaResults.set(data);
      this.isLoading.set(false);
    });
  }

  onSearch() {
    if (this.searchTimeout) {
      clearTimeout(this.searchTimeout);
    }
    
    if (!this.searchQuery.trim()) {
      if (this.searchType === 'media') {
        this.fetchAll();
      } else {
        this.userResults.set([]);
        this.isLoading.set(false);
      }
      return;
    }

    this.isLoading.set(true);
    this.searchTimeout = setTimeout(() => {
      if (this.searchType === 'media') {
        this.mediaService.searchMedia(this.searchQuery).subscribe(data => {
          this.mediaResults.set(data);
          this.isLoading.set(false);
        });
      } else {
        this.userService.searchUsers(this.searchQuery).subscribe(data => {
          this.userResults.set(data);
          this.isLoading.set(false);
        });
      }
    }, 300);
  }

  addToWatchlist(id: string) {
    this.mediaService.addToWatchlist(id).subscribe(() => {
      // Handled
    });
  }
}
