import { TestBed, ComponentFixture } from '@angular/core/testing';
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
  let logoutMock: jest.Mock;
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
    logoutMock = jest.fn();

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
        { provide: AuthStore, useValue: { user: userMock, logout: logoutMock } },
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

  it('renders the account menu entries', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mi perfil');
    expect(text).toContain('Configuración');
    expect(text).toContain('Cerrar sesión');
  });

  it('opens the account menu when the profile pill is clicked', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const summary = fixture.nativeElement.querySelector('.syn-menu summary') as HTMLElement;
    summary.click();
    fixture.detectChanges();

    const details = fixture.nativeElement.querySelector('.syn-menu') as HTMLDetailsElement;
    expect(details.open).toBe(true);
  });

  it('closes the notification bell when the account menu is opened', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    const bell = fixture.nativeElement.querySelector(
      '.user-header__dropdown'
    ) as HTMLDetailsElement;
    bell.open = true;
    bell.dispatchEvent(new Event('toggle'));
    fixture.detectChanges();
    expect(bell.open).toBe(true);

    openAccountMenu(fixture);
    expect(bell.open).toBe(false);
  });

  it('closes the account menu when the notification bell is opened', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    openAccountMenu(fixture);

    const bell = fixture.nativeElement.querySelector(
      '.user-header__dropdown'
    ) as HTMLDetailsElement;
    bell.open = true;
    bell.dispatchEvent(new Event('toggle'));
    fixture.detectChanges();

    expect(accountMenu(fixture).open).toBe(false);
  });

  it('logs out when "Cerrar sesión" is selected', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();

    clickMenuItem(fixture, 'Cerrar sesión');

    expect(logoutMock).toHaveBeenCalledTimes(1);
    expect(accountMenu(fixture).open).toBe(false);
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

  it('navigates to profile when "Mi perfil" is selected', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    clickMenuItem(fixture, 'Mi perfil');

    expect(navigateSpy).toHaveBeenCalledWith(['/profile']);
  });

  it('navigates to settings when "Configuración" is selected from the menu', () => {
    const fixture = TestBed.createComponent(UserHeaderComponent);
    fixture.detectChanges();
    const navigateSpy = jest.spyOn(router, 'navigate').mockResolvedValue(true);

    clickMenuItem(fixture, 'Configuración');

    expect(navigateSpy).toHaveBeenCalledWith(['/settings']);
  });
});

function accountMenu(fixture: ComponentFixture<UserHeaderComponent>): HTMLDetailsElement {
  return fixture.nativeElement.querySelector('.syn-menu') as HTMLDetailsElement;
}

function openAccountMenu(fixture: ComponentFixture<UserHeaderComponent>): void {
  const menu = accountMenu(fixture);
  menu.open = true;
  menu.dispatchEvent(new Event('toggle'));
  fixture.detectChanges();
}

function clickMenuItem(fixture: ComponentFixture<UserHeaderComponent>, label: string): void {
  openAccountMenu(fixture);
  const items = Array.from(
    fixture.nativeElement.querySelectorAll('[role="menuitem"]') as NodeListOf<HTMLButtonElement>
  );
  const item = items.find(button => button.textContent?.trim() === label);
  item?.click();
  fixture.detectChanges();
}
