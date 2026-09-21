import { TestBed } from '@angular/core/testing';
import { ChatHeaderComponent } from './chat-header.component';
import { ChatHeaderAction } from '../../models/chat-view.model';

describe('ChatHeaderComponent task action', () => {
  it('waits for chat context before emitting the task action and has no fabricated count', () => {
    const fixture = TestBed.createComponent(ChatHeaderComponent);
    fixture.componentRef.setInput('channel', { name: 'Planning', members: [], memberCount: 0 });
    fixture.componentRef.setInput('tasksEnabled', false);
    const emitted: ChatHeaderAction[] = [];
    fixture.componentInstance.action.subscribe(action => emitted.push(action));
    fixture.detectChanges();
    const button: HTMLButtonElement = fixture.nativeElement.querySelector(
      'button[aria-label="Tareas"]'
    );
    expect(button.disabled).toBe(true);
    button.click();
    expect(emitted).toEqual([]);
    fixture.componentRef.setInput('tasksEnabled', true);
    fixture.detectChanges();
    button.click();
    expect(emitted).toEqual([ChatHeaderAction.Tasks]);
    expect(button.querySelector('.chat-header__badge')).toBeNull();
  });
});
