import { Component, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { UserService, CustomList, ListItem } from '../../core/services/user.service';
import { forkJoin } from 'rxjs';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-list-view',
  standalone: true,
  imports: [CommonModule, RouterLink, IconComponent],
  templateUrl: './list-view.component.html',
  styleUrl: './list-view.component.scss'
})
export class ListViewComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private userService = inject(UserService);

  username = signal<string>('');
  slug = signal<string>('');
  
  listDetails = signal<CustomList | null>(null);
  listItems = signal<ListItem[]>([]);
  loading = signal(true);

  ngOnInit() {
    this.route.paramMap.subscribe(params => {
      const username = params.get('username');
      const slug = params.get('slug');
      
      if (username && slug) {
        this.username.set(username);
        this.slug.set(slug);
        this.loadList(username, slug);
      }
    });
  }

  loadList(username: string, slug: string) {
    this.loading.set(true);
    forkJoin({
      details: this.userService.getListDetails(username, slug),
      items: this.userService.getListItems(username, slug)
    }).subscribe({
      next: (data) => {
        this.listDetails.set(data.details);
        this.listItems.set(data.items || []);
        this.loading.set(false);
      },
      error: (err) => {
        console.error('Failed to load list details', err);
        this.loading.set(false);
      }
    });
  }
}
