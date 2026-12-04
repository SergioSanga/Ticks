import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app.component';
import { PresenceService } from './core/services/presence.service';
import { AuthStore } from './features/auth/store/auth.store';
import { NotificationRealtimeService } from './features/notifications/services/notification-realtime.service';

describe('AppComponent', () => {
  const hydrate = jest.fn();
  const startTracking = jest.fn();
  const startNotifications = jest.fn();

  beforeEach(async () => {
    jest.clearAllMocks();
    hydrate.mockResolvedValue(undefined);
    await TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [
        provideHttpClient(),
        provideRouter([]),
        { provide: AuthStore, useValue: { hydrate, isAuthenticated: () => true } },
        { provide: PresenceService, useValue: { startTracking } },
        { provide: NotificationRealtimeService, useValue: { start: startNotifications } },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it(`should have the 'ticks-app' title`, () => {
    const fixture = TestBed.createComponent(AppComponent);
    const app = fixture.componentInstance;
    expect(app.title).toEqual('ticks-app');
  });

  it('should render the router outlet', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('router-outlet')).not.toBeNull();
  });

  it('starts notification monitoring after auth hydration', async () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    expect(startNotifications).not.toHaveBeenCalled();

    await fixture.whenStable();

    expect(hydrate).toHaveBeenCalledTimes(1);
    expect(startNotifications).toHaveBeenCalledWith(true);
  });
});
