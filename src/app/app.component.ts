import { Component, ChangeDetectionStrategy, inject, OnInit } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthStore } from './features/auth/store/auth.store';
import { PresenceService } from './core/services/presence.service';
import { ThemeService } from './core/services/theme.service';
import { NotificationRealtimeService } from './features/notifications/services/notification-realtime.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AppComponent implements OnInit {
  private readonly authStore = inject(AuthStore);
  private readonly presenceService = inject(PresenceService);
  private readonly notificationRealtime = inject(NotificationRealtimeService);
  private readonly themeService = inject(ThemeService);

  title = 'ticks-app';

  ngOnInit(): void {
    this.presenceService.startTracking();
    void this.initializeNotifications();
  }

  private async initializeNotifications(): Promise<void> {
    await this.authStore.hydrate();
    this.notificationRealtime.start(this.authStore.isAuthenticated());
  }
}
