import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  { path: 'login', loadComponent: () => import('./features/auth/login.component').then(m => m.LoginComponent) },
  { path: 'register', loadComponent: () => import('./features/auth/register.component').then(m => m.RegisterComponent) },
  { path: 'dashboard', loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent), canActivate: [authGuard] },
  { path: 'discover', loadComponent: () => import('./features/discover/discover.component').then(m => m.DiscoverComponent), canActivate: [authGuard] },
  { path: 'history', loadComponent: () => import('./features/history/history.component').then(m => m.HistoryComponent), canActivate: [authGuard] },
  { path: 'settings', loadComponent: () => import('./features/settings/settings.component').then(m => m.SettingsComponent), canActivate: [authGuard] },
  { path: 'movies', loadComponent: () => import('./features/collection/collection.component').then(m => m.CollectionComponent), canActivate: [authGuard], data: { type: 'MOVIE' } },
  { path: 'tv-shows', loadComponent: () => import('./features/collection/collection.component').then(m => m.CollectionComponent), canActivate: [authGuard], data: { type: 'TV' } },
  { path: 'statistics', loadComponent: () => import('./features/statistics/statistics.component').then(m => m.StatisticsComponent), canActivate: [authGuard] },
  { path: 'media/:id', loadComponent: () => import('./features/media-details/media-details.component').then(m => m.MediaDetailsComponent), canActivate: [authGuard] },
  { path: 'media/:slug/season/:seasonNumber', loadComponent: () => import('./pages/season-details/season-details').then(m => m.SeasonDetails), canActivate: [authGuard] },
  { path: ':username', loadComponent: () => import('./features/profile/profile.component').then(m => m.ProfileComponent), canActivate: [authGuard] },
  { path: ':username/lists/:slug', loadComponent: () => import('./features/lists/list-view.component').then(m => m.ListViewComponent), canActivate: [authGuard] },
  { path: '**', redirectTo: 'dashboard' }
];
