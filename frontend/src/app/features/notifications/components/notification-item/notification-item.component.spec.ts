import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Notification, NotificationType } from '../../models/notification.model';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { I18nService } from '../../../../core/services/i18n.service';
import { NotificationItemComponent } from './notification-item.component';

const notification = (overrides: Partial<Notification> = {}): Notification => ({
  id: 'notification-1',
  type: NotificationType.Mention,
  user: { name: 'Alice', initials: 'A', color: AvatarColor.Blurple },
  title: 'You were mentioned',
  createdAt: '2026-09-11T12:00:00Z',
  read: false,
  ...overrides,
});

describe('NotificationItemComponent', () => {
  let fixture: ComponentFixture<NotificationItemComponent>;
  let host: HTMLElement;
  let translate: jest.Mock;

  const translations: Record<string, string> = {
    'notification.mention.title': 'Te mencionaron',
  };

  beforeEach(async () => {
    translate = jest.fn(key => translations[key] ?? key);

    await TestBed.configureTestingModule({
      imports: [NotificationItemComponent],
      providers: [{ provide: I18nService, useValue: { translate } }],
    }).compileComponents();

    fixture = TestBed.createComponent(NotificationItemComponent);
    host = fixture.nativeElement as HTMLElement;
  });

  it('renders actor name and verb for a non-system notification', () => {
    fixture.componentRef.setInput('item', notification());
    fixture.detectChanges();

    expect(host.textContent).toContain('Alice');
    expect(host.textContent).toContain('te mencionó');
    expect(host.textContent).not.toContain('Ticks');
  });

  it('renders "Ticks" label and hides the verb for a system notification', () => {
    fixture.componentRef.setInput(
      'item',
      notification({
        titleKey: 'notification.welcome.title',
        title: 'Bienvenido a Ticks',
      })
    );
    fixture.detectChanges();

    expect(host.textContent).toContain('Ticks');
    expect(host.textContent).toContain('Bienvenido a Ticks');
    expect(host.textContent).not.toContain('te mencionó');
    expect(host.textContent).not.toContain('Alice');
  });

  it('uses a T avatar for system notifications', () => {
    fixture.componentRef.setInput(
      'item',
      notification({ titleKey: 'notification.workspaceJoined.title' })
    );
    fixture.detectChanges();

    const avatar = host.querySelector('app-avatar');
    expect(avatar?.getAttribute('ng-reflect-initials')).toBe('T');
  });

  it('localizes the title via titleKey when a translation exists', () => {
    fixture.componentRef.setInput('item', notification({ titleKey: 'notification.mention.title' }));
    fixture.detectChanges();

    expect(translate).toHaveBeenCalledWith('notification.mention.title');
    expect(host.textContent).toContain('Te mencionaron');
    expect(host.textContent).not.toContain('You were mentioned');
  });

  it('keeps the raw title when the titleKey has no translation', () => {
    fixture.componentRef.setInput(
      'item',
      notification({ titleKey: 'notification.unknown.key', title: 'Custom title' })
    );
    fixture.detectChanges();

    expect(host.textContent).toContain('Custom title');
    expect(host.textContent).not.toContain('notification.unknown.key');
  });

  describe('grouped mode', () => {
    const activateRow = () => host.querySelector<HTMLElement>('.notifications__item')?.click();
    const clickChevron = () =>
      host.querySelector<HTMLButtonElement>('.notifications__item-chevron')?.click();

    let view: jest.Mock;
    let toggle: jest.Mock;

    beforeEach(() => {
      view = jest.fn();
      toggle = jest.fn();
      fixture.componentInstance.view.subscribe(view);
      fixture.componentInstance.toggled.subscribe(toggle);
    });

    it('emits view and renders no chevron for a single notification', () => {
      fixture.componentRef.setInput('item', notification());
      fixture.detectChanges();

      activateRow();

      expect(view).toHaveBeenCalledTimes(1);
      expect(toggle).not.toHaveBeenCalled();
      expect(host.querySelector('.notifications__item-chevron')).toBeNull();
      expect(host.querySelector('.notifications__item-count')).toBeNull();
    });

    it('shows a +N badge and expands on row click when collapsed', () => {
      fixture.componentRef.setInput('item', notification());
      fixture.componentRef.setInput('groupCount', 3);
      fixture.componentRef.setInput('expanded', false);
      fixture.detectChanges();

      activateRow();

      expect(host.textContent).toContain('+2');
      expect(toggle).toHaveBeenCalledTimes(1);
      expect(view).not.toHaveBeenCalled();
    });

    it('emits view on row click when expanded, and toggles only from the chevron', () => {
      fixture.componentRef.setInput('item', notification());
      fixture.componentRef.setInput('groupCount', 3);
      fixture.componentRef.setInput('expanded', true);
      fixture.detectChanges();

      activateRow();

      expect(view).toHaveBeenCalledTimes(1);
      expect(toggle).not.toHaveBeenCalled();

      clickChevron();

      expect(toggle).toHaveBeenCalledTimes(1);
      expect(view).toHaveBeenCalledTimes(1);
    });
  });
});
