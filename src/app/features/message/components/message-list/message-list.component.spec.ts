import { TestBed } from '@angular/core/testing';
import { MessageListComponent } from './message-list.component';

describe('MessageListComponent older loading', () => {
  const render = (loadingOlder: boolean): HTMLElement => {
    const fixture = TestBed.createComponent(MessageListComponent);
    fixture.componentRef.setInput('groups', []);
    fixture.componentRef.setInput('currentUserId', 'user-1');
    fixture.componentRef.setInput('loadingOlder', loadingOlder);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  };

  it('shows the loading indicator while older messages are fetched', () => {
    const host = render(true);

    const status = host.querySelector<HTMLElement>('[role="status"]');
    expect(status).not.toBeNull();
    expect(status?.textContent).toContain('Cargando mensajes anteriores');
    expect(host.querySelector('.syn-spinner')).not.toBeNull();
  });

  it('hides the loading indicator when idle', () => {
    const host = render(false);

    expect(host.querySelector('[role="status"]')).toBeNull();
  });
});
