import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { UserService, UserProfile, UserStats, Activity, CustomList } from '../../core/services/user.service';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule, RouterLink, SidebarComponent, IconComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);

  profile = signal<UserProfile | null>(null);
  stats = signal<UserStats | null>(null);
  activity = signal<Activity[]>([]);
  favorites = signal<any[]>([]);
  customLists = signal<CustomList[]>([]);
  
  username = signal<string>('');
  activeTab = signal<'activity' | 'favorites' | 'lists'>('activity');
  loading = signal(true);

  ngOnInit() {
    this.route.paramMap.subscribe(params => {
      const username = params.get('username');
      if (username) {
        this.username.set(username);
        this.loadProfileData(username);
      }
    });
  }

  loadProfileData(username: string) {
    // Reset state
    this.profile.set(null);
    this.stats.set(null);
    this.activity.set([]);
    this.favorites.set([]);
    this.customLists.set([]);
    this.loading.set(true);

    // Load Profile independently
    this.userService.getProfile(username).subscribe({
      next: (profile) => {
        this.profile.set(profile);
        this.loading.set(false); // Stop main spinner once profile loads
      },
      error: (err) => {
        console.error('Failed to load profile', err);
        this.loading.set(false);
      }
    });

    // Load others independently
    this.userService.getStats(username).subscribe({
      next: (stats) => this.stats.set(stats),
      error: (err) => console.error('Failed to load stats', err)
    });

    this.userService.getActivity(username).subscribe({
      next: (activity) => this.activity.set(activity || []),
      error: (err) => console.error('Failed to load activity', err)
    });

    this.userService.getFavorites(username).subscribe({
      next: (favorites) => this.favorites.set(favorites || []),
      error: (err) => console.error('Failed to load favorites', err)
    });

    this.userService.getCustomLists(username).subscribe({
      next: (lists) => this.customLists.set(lists || []),
      error: (err) => console.error('Failed to load lists', err)
    });
  }

  toggleFollow() {
    const prof = this.profile();
    if (!prof) return;
    
    if (prof.isFollowing) {
      this.userService.unfollowUser(this.username()).subscribe(() => {
        this.profile.update(p => p ? { ...p, isFollowing: false, followersCount: Math.max(0, p.followersCount - 1) } : null);
      });
    } else {
      this.userService.followUser(this.username()).subscribe(() => {
        this.profile.update(p => p ? { ...p, isFollowing: true, followersCount: p.followersCount + 1 } : null);
      });
    }
  }

  formatMinutes(totalMinutes: number): string {
    if (!totalMinutes) return '0 minutes';
    
    const minutesInHour = 60;
    const hoursInDay = 24;
    const daysInMonth = 30; // Approx

    const minutesInDay = minutesInHour * hoursInDay;
    const minutesInMonth = minutesInDay * daysInMonth;

    const months = Math.floor(totalMinutes / minutesInMonth);
    let remainingMinutes = totalMinutes % minutesInMonth;

    const days = Math.floor(remainingMinutes / minutesInDay);
    remainingMinutes %= minutesInDay;

    const hours = Math.floor(remainingMinutes / minutesInHour);
    
    const parts = [];
    if (months > 0) parts.push(`${months} Month${months > 1 ? 's' : ''}`);
    if (days > 0) parts.push(`${days} Day${days > 1 ? 's' : ''}`);
    if (hours > 0) parts.push(`${hours} Hour${hours > 1 ? 's' : ''}`);
    
    if (parts.length === 0) {
      return `${totalMinutes} Minute${totalMinutes !== 1 ? 's' : ''}`;
    }

    return parts.join(', ');
  }
}
