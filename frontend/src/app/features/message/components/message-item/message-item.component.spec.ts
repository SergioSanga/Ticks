import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MessageStore } from '../../store/message.store';
import { ChatMessage } from '../../models/chat-view.model';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { MessageItemComponent } from './message-item.component';

describe('MessageItemComponent reactions', () => {
  let fixture: ComponentFixture<MessageItemComponent>;
  let host: HTMLElement;
  let toggleReaction: jest.Mock;
  let threadOpened: jest.Mock;
  let canManagePins: jest.Mock;
  let setMessagePinned: jest.Mock;

  const message = (reacted = false): ChatMessage => ({
    id: 'message-1',
    author: {
      name: 'Ada',
      initials: 'A',
      color: AvatarColor.Blurple,
      userId: 'user-1',
    },
    time: '10:00',
    body: 'Message body',
    reactions: [{ emoji: '👍', count: reacted ? 1 : 0, reacted }],
  });

  beforeEach(async () => {
    toggleReaction = jest.fn().mockResolvedValue(true);
    canManagePins = jest.fn().mockReturnValue(false);
    setMessagePinned = jest.fn().mockResolvedValue(true);

    await TestBed.configureTestingModule({
      imports: [MessageItemComponent],
      providers: [
        {
          provide: MessageStore,
          useValue: {
            toggleReaction,
            threadRoot: () => null,
            canManagePins,
            setMessagePinned,
            pinActionId: () => null,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(MessageItemComponent);
    host = fixture.nativeElement as HTMLElement;
    threadOpened = jest.fn();
    fixture.componentInstance.threadOpen.subscribe(threadOpened);
  });

  const selectMenuAction = (label: string): void => {
    const item = Array.from(host.querySelectorAll<HTMLButtonElement>('[role="menuitem"]')).find(
      button => button.textContent?.includes(label)
    );
    item?.click();
    fixture.detectChanges();
  };

  it('sends a picker reaction without opening a thread', () => {
    fixture.componentRef.setInput('message', message());
    fixture.detectChanges();

    selectMenuAction('Añadir reacción');
    const emoji = Array.from(
      host.querySelectorAll<HTMLButtonElement>('.syn-reaction-picker__emoji')
    ).find(button => button.textContent?.trim() === '😀');
    emoji?.click();

    expect(toggleReaction).toHaveBeenCalledWith('message-1', '😀');
    expect(threadOpened).not.toHaveBeenCalled();
  });

  it('removes an existing reaction without opening a thread', () => {
    fixture.componentRef.setInput('message', message(true));
    fixture.detectChanges();

    host.querySelector<HTMLButtonElement>('[aria-label^="Reaccionar con 👍"]')?.click();

    expect(toggleReaction).toHaveBeenCalledWith('message-1', '👍');
    expect(threadOpened).not.toHaveBeenCalled();
  });

  it('pins a message without opening its thread', () => {
    canManagePins.mockReturnValue(true);
    fixture.componentRef.setInput('message', message());
    fixture.detectChanges();

    selectMenuAction('Fijar mensaje');

    expect(setMessagePinned).toHaveBeenCalledWith('message-1', true);
    expect(threadOpened).not.toHaveBeenCalled();
  });

  it('hides pin actions from ordinary members', () => {
    fixture.componentRef.setInput('message', { ...message(), pinned: true });
    fixture.detectChanges();
    const labels = Array.from(host.querySelectorAll('[role="menuitem"]')).map(
      item => item.textContent ?? ''
    );
    expect(
      labels.some(label => label.includes('Fijar mensaje') || label.includes('Desfijar mensaje'))
    ).toBe(false);
    expect(host.textContent).toContain('Fijado');
  });

  it('isolates reaction pointer and keyboard events from thread handlers', () => {
    fixture.componentRef.setInput('message', message());
    fixture.detectChanges();
    const listener = jest.fn();
    host.addEventListener('pointerdown', listener);
    host.addEventListener('keydown', listener);

    selectMenuAction('Añadir reacción');
    const picker = host.querySelector('.message__picker');
    expect(picker).not.toBeNull();
    expect(host.querySelector('app-reaction-picker')).not.toBeNull();

    picker!.dispatchEvent(new Event('pointerdown', { bubbles: true }));
    picker!.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));

    expect(listener).not.toHaveBeenCalled();
    expect(threadOpened).not.toHaveBeenCalled();
  });

  it('requests deletion of own messages from the menu', () => {
    const deleteRequested = jest.fn();
    fixture.componentInstance.deleteRequested.subscribe(deleteRequested);
    fixture.componentRef.setInput('message', message());
    fixture.componentRef.setInput('self', true);
    fixture.detectChanges();

    selectMenuAction('Eliminar mensaje');

    expect(deleteRequested).toHaveBeenCalledWith(message());
  });

  it('hides the delete action from other authors', () => {
    fixture.componentRef.setInput('message', message());
    fixture.componentRef.setInput('self', false);
    fixture.detectChanges();
    const labels = Array.from(host.querySelectorAll('[role="menuitem"]')).map(
      item => item.textContent ?? ''
    );
    expect(labels.some(label => label.includes('Eliminar mensaje'))).toBe(false);
  });
});
