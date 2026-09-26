import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { FULL_ROUTES } from '../../../../core/constants';
import { NotificationSoundService } from '../../../notifications/services/notification-sound.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { NotificationPreferencesService } from '../../services/notification-preferences.service';

@Component({
  selector: 'app-notification-settings',
  standalone: true,
  templateUrl: './notification-settings.component.html',
  styleUrl: './notification-settings.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotificationSettingsComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly preferencesService = inject(NotificationPreferencesService);
  private readonly notificationSound = inject(NotificationSoundService);
  protected readonly workspaceStore = inject(WorkspaceStore);

  protected readonly notifyOnReplies = signal(true);
  protected readonly soundEnabled = signal(true);
  protected readonly isLoading = signal(false);
  protected readonly isReady = signal(false);
  protected readonly error = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId) return;
    this.isLoading.set(true);
    try {
      const preference = await firstValueFrom(this.preferencesService.getPreference(workspaceId));
      this.notifyOnReplies.set(preference.notifyOnReplies);
      this.soundEnabled.set(preference.soundEnabled);
      this.isReady.set(true);
    } catch {
      this.error.set('No pudimos cargar las preferencias de este workspace.');
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async toggleReplies(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const previous = this.notifyOnReplies();
    input.checked = previous;
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId || !this.isReady() || this.isLoading()) return;

    const next = !previous;
    this.notifyOnReplies.set(next);
    this.isLoading.set(true);
    this.error.set(null);
    try {
      const preference = await firstValueFrom(
        this.preferencesService.updatePreference(workspaceId, { notifyOnReplies: next })
      );
      this.notifyOnReplies.set(preference.notifyOnReplies);
    } catch {
      this.notifyOnReplies.set(previous);
      this.error.set('No pudimos actualizar las notificaciones de respuestas.');
    } finally {
      this.isLoading.set(false);
    }
  }

  protected async toggleSound(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const previous = this.soundEnabled();
    input.checked = previous;
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId || !this.isReady() || this.isLoading()) return;

    const next = !previous;
    this.soundEnabled.set(next);
    this.notificationSound.setEnabled(next);
    if (next) this.notificationSound.play();
    this.isLoading.set(true);
    this.error.set(null);
    try {
      const preference = await firstValueFrom(
        this.preferencesService.updatePreference(workspaceId, { soundEnabled: next })
      );
      this.soundEnabled.set(preference.soundEnabled);
      this.notificationSound.setEnabled(preference.soundEnabled);
    } catch {
      this.soundEnabled.set(previous);
      this.notificationSound.setEnabled(previous);
      this.error.set('No pudimos actualizar el sonido de notificaciones.');
    } finally {
      this.isLoading.set(false);
    }
  }

  protected goBack(): void {
    void this.router.navigate([FULL_ROUTES.SETTINGS]);
  }

  protected goToWorkspaces(): void {
    void this.router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
  }
}
