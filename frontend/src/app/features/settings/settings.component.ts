import { Component, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SidebarComponent } from '../../shared/layout/sidebar.component';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [CommonModule, SidebarComponent, FormsModule, IconComponent],
  templateUrl: './settings.component.html',
  styleUrl: './settings.component.scss'
})
export class SettingsComponent implements OnInit, OnDestroy {
  activeTab = signal('import');
  currentUsername = localStorage.getItem('username') || 'User';
  
  selectedTemplate = '';
  isUploading = signal(false);
  uploadResult = signal<string | null>(null);
  batches = signal<any[]>([]);
  
  importStatus = signal<any>(null);
  private statusInterval: any;

  privacyLevel = 'PUBLIC';
  isSaving = signal(false);
  saveSuccessMessage = signal<string | null>(null);

  constructor(private http: HttpClient) {}

  ngOnInit() {
    this.loadBatches();
    this.checkInitialStatus();
    this.loadProfile();
  }

  ngOnDestroy() {
    if (this.statusInterval) clearInterval(this.statusInterval);
  }

  checkInitialStatus() {
    this.http.get<any>('/api/v1/import/status').subscribe(res => {
      if (res && res.isRunning) {
        this.importStatus.set(res);
        this.startPollingStatus();
      }
    });
  }

  startPollingStatus() {
    if (this.statusInterval) clearInterval(this.statusInterval);
    this.statusInterval = setInterval(() => {
      this.http.get<any>('/api/v1/import/status').subscribe({
        next: (res) => {
          this.importStatus.set(res);
          if (res && res.isRunning === false) {
            clearInterval(this.statusInterval);
            this.loadBatches();
            if (res.processed > 0) {
              this.uploadResult.set('Import finished! Processed ' + res.processed + ' records.');
            }
          }
        },
        error: () => {
          clearInterval(this.statusInterval);
        }
      });
    }, 1500);
  }

  loadBatches() {
    this.http.get<any[]>('/api/v1/import/batches').subscribe({
      next: (res) => this.batches.set(res),
      error: (err) => console.error('Failed to load batches', err)
    });
  }

  triggerFileInput(template: string) {
    this.selectedTemplate = template;
    const fileInput = document.querySelector('input[type="file"]') as HTMLInputElement;
    if (fileInput) fileInput.click();
  }

  onFileSelected(event: Event) {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      const file = input.files[0];
      this.uploadFile(file, this.selectedTemplate);
      input.value = '';
    }
  }

  uploadFile(file: File, template: string) {
    this.isUploading.set(true);
    this.uploadResult.set(null);
    this.importStatus.set(null);
    
    const formData = new FormData();
    formData.append('file', file);
    formData.append('template', template);

    this.http.post('/api/v1/import/csv', formData, { responseType: 'text' }).subscribe({
      next: (res) => {
        this.isUploading.set(false);
        // Start tracking background import
        this.startPollingStatus();
      },
      error: (err) => {
        this.isUploading.set(false);
        this.uploadResult.set('Error uploading file: ' + err.message);
      }
    });
  }

  rollbackBatch(batchId: string) {
    if (!confirm('Are you sure you want to rollback this import? All watch history items created in this batch will be removed.')) return;
    
    this.http.delete('/api/v1/import/batches/' + batchId, { responseType: 'text' }).subscribe({
      next: () => {
        this.uploadResult.set('Batch rolled back successfully.');
        this.loadBatches();
      },
      error: (err) => {
        alert('Failed to rollback batch: ' + err.message);
      }
    });
  }

  loadProfile() {
    const username = localStorage.getItem('username');
    if (!username) return;
    
    this.http.get<any>('/api/v1/users/' + username).subscribe({
      next: (res) => {
        if (res.privacyLevel) {
          this.privacyLevel = res.privacyLevel;
        }
      },
      error: (err) => console.error('Failed to load profile', err)
    });
  }

  savePrivacy() {
    const username = localStorage.getItem('username');
    if (!username) return;

    this.isSaving.set(true);
    this.saveSuccessMessage.set(null);

    this.http.put('/api/v1/users/' + username + '/privacy', { privacyLevel: this.privacyLevel }).subscribe({
      next: () => {
        this.isSaving.set(false);
        this.saveSuccessMessage.set('Privacy settings updated successfully.');
        setTimeout(() => this.saveSuccessMessage.set(null), 3000);
      },
      error: (err) => {
        this.isSaving.set(false);
        alert('Failed to update privacy settings: ' + err.message);
      }
    });
  }
}
