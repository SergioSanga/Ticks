import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { provideRouter, Router } from '@angular/router';
import { AuthStore } from '../../../features/auth/store/auth.store';
import { NotificationsStore } from '../../../features/notifications/store/notifications.store';
import { PresenceService } from '../../../core/services/presence.service';
import { I18nService } from '../../../core/services/i18n.service';
import { UserHeaderComponent } from './user-header.component';
import { UserStatus } from '../../../models/user.model';
import {
  Notification,
  NotificationType,
} from '../../../features/notifications/models/notification.model';
import { AvatarColor } from '../../../features/workspace/models/chat-view.model';

describe('UserHeaderComponent', () => {
  let router: Router;
  let userMock: jest.Mock;
  let currentStatus: ReturnType<typeof signal<UserStatus>>;
  let latestItemsSignal: ReturnType<typeof signal<Notification[]>>;
  let notificationsStore: {
    unreadCount: ReturnType<typeof signal<number | null>>;
    latestItems: ReturnType<typeof signal<Notification[]>>;
    isLoadingRecent: ReturnType<typeof signal<boolean>>;
    loadUnreadCount: jest.Mock;
    refreshRecent: jest.Mock;
    markAsRead: jest.Mock;
    markAllRead: jest.Mock;
  };

  beforeEach(() => {
    userMock = jest.fn(() => ({
      id: 'user-1',
      name: 'Ana Garcia',
      username: 'ana',
      email: 'ana@example.com',
      status: UserStatus.ONLINE,
    }));
    currentStatus = signal<UserStatus>(UserStatus.ONLINE);
    latestItemsSignal = signal<Notification[]>([]);

    notificationsStore = {
      unreadCount: signal<number | null>(0),
      latestItems: latestItemsSignal,
      isLoadingRecent: signal(false),
      loadUnreadCount: jest.fn(),
      refreshRecent: jest.fn(),
      markAsRead: jest.fn(),
      markAllRead: jest.fn(),
    };

    TestBed.configureTestingModule({
      imports: [UserHeaderComponent],
      providers: [
        provideRouter([]),
        { provide: AuthStore, useValue: { user: userMock } },
        { provide: NotificationsStore, useValue: notificationsStore },
        { provide: I18nService, useValue: { translate: (key: string) => key } },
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

  it('refreshes recent notifications when the bell dropdown is opened', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const details = fixture.nativeElement.querySelector(
      '.user-header__dropdown'
    ) as HTMLDetailsElement;
    details.open = true;
    details.dispatchEvent(new Event('toggle'));
    fixture.detectChanges();

    expect(notificationsStore.refreshRecent).toHaveBeenCalled();
  });

  it('marks the notification as read and navigates when an item is clicked', () => {
    latestItemsSignal.set([
      {
        id: 'n1',
        type: NotificationType.Dm,
        user: { name: 'Luis', initials: 'L', color: AvatarColor.Blurple },
        linkType: 'MESSAGE',
        linkId: 'msg-1',
        conversationId: 'conv-1',
        title: 'Nuevo mensaje',
        createdAt: new Date().toISOString(),
        read: false,
      },
    ]);
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const item = fixture.nativeElement.querySelector('.notifications__item') as HTMLElement;
    item.click();

    expect(notificationsStore.markAsRead).toHaveBeenCalledWith('n1');
    expect(navigateSpy).toHaveBeenCalledWith(['/messages'], {
      queryParams: { conversationId: 'conv-1', messageId: 'msg-1' },
    });
  });

  it('navigates to the full notifications list from the dropdown footer', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    const buttons = fixture.nativeElement.querySelectorAll(
      'button'
    ) as NodeListOf<HTMLButtonElement>;
    const all = Array.from(buttons).find(b => b.textContent?.trim() === 'Ver todas');
    all?.click();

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
