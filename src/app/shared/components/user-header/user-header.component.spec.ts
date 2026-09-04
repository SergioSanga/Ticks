import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter, Router } from '@angular/router';
import { AuthStore } from '../../../features/auth/store/auth.store';
import { NotificationsStore } from '../../../features/notifications/store/notifications.store';
import { PresenceService } from '../../../core/services/presence.service';
import { UserHeaderComponent } from './user-header.component';
import { UserStatus } from '../../../models/user.model';

describe('UserHeaderComponent', () => {
  let router: Router;
  let userMock: jest.Mock;
  let currentStatus: ReturnType<typeof signal<UserStatus>>;

  beforeEach(() => {
    userMock = jest.fn(() => ({
      id: 'user-1',
      name: 'Ana Garcia',
      username: 'ana',
      email: 'ana@example.com',
      status: UserStatus.ONLINE,
    }));
    currentStatus = signal<UserStatus>(UserStatus.ONLINE);

    TestBed.configureTestingModule({
      imports: [UserHeaderComponent],
      providers: [
        provideRouter([]),
        { provide: AuthStore, useValue: { user: userMock } },
        {
          provide: NotificationsStore,
          useValue: {
            unreadCount: signal<number | null>(0),
            loadUnreadCount: jest.fn(),
          },
        },
        {
          provide: PresenceService,
          useValue: {
            currentStatus: currentStatus.asReadonly(),
          },
        },
      ],
    });

    router = TestBed.inject(Router);
  });

  it('renders the user name and initials', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Ana Garcia');
    expect(text).toContain('AG');
  });

  it('maps the online status to its Spanish label', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Activo');
  });

  it('falls back to a generic status when unknown', () => {
    currentStatus.set('unknown' as UserStatus);
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Desconectado');
  });

  it('falls back to placeholder initials and name when missing', () => {
    userMock.mockReturnValue({ name: '', status: null });
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Usuario');
    expect(text).toContain('U');
  });

  it('does not render a logout button', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).not.toContain('Cerrar sesión');
  });

  it('navigates to settings when the settings button is clicked', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const buttons = fixture.nativeElement.querySelectorAll(
      'button'
    ) as NodeListOf<HTMLButtonElement>;
    const settings = Array.from(buttons).find(
      b => b.getAttribute('aria-label') === 'Configuración'
    );
    settings?.click();

    expect(navigateSpy).toHaveBeenCalledWith(['/settings']);
  });

  it('navigates to notifications when the notifications button is clicked', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const buttons = fixture.nativeElement.querySelectorAll(
      'button'
    ) as NodeListOf<HTMLButtonElement>;
    const notifications = Array.from(buttons).find(
      b => b.getAttribute('aria-label') === 'Notificaciones'
    );
    notifications?.click();

    expect(navigateSpy).toHaveBeenCalledWith(['/notifications']);
  });

  it('navigates to profile when the user block is clicked', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const user = fixture.nativeElement.querySelector('.user-header__user') as HTMLElement;
    user.click();

    expect(navigateSpy).toHaveBeenCalledWith(['/profile']);
  });
});
