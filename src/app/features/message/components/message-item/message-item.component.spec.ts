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

  it('sends a picker reaction without opening a thread', () => {
    fixture.componentRef.setInput('message', message());
    fixture.detectChanges();

    host.querySelector<HTMLButtonElement>('[aria-label="Añadir reacción"]')?.click();
    fixture.detectChanges();
    host.querySelector<HTMLButtonElement>('[aria-label="Reaccionar con 😀"]')?.click();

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
    host.querySelector<HTMLButtonElement>('[aria-label="Fijar mensaje"]')!.click();
    expect(setMessagePinned).toHaveBeenCalledWith('message-1', true);
    expect(threadOpened).not.toHaveBeenCalled();
  });

  it('hides pin actions from ordinary members', () => {
    fixture.componentRef.setInput('message', { ...message(), pinned: true });
    fixture.detectChanges();
    expect(host.querySelector('[aria-label="Desfijar mensaje"]')).toBeNull();
    expect(host.textContent).toContain('Fijado');
  });
  it('isolates reaction pointer and keyboard events from thread handlers', () => {
    fixture.componentRef.setInput('message', message());
    fixture.detectChanges();
    const listener = jest.fn();
    host.addEventListener('pointerdown', listener);
    host.addEventListener('keydown', listener);
    const button = host.querySelector<HTMLButtonElement>('[aria-label="Añadir reacción"]')!;
    button.dispatchEvent(new Event('pointerdown', { bubbles: true }));
    button.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    button.click();
    fixture.detectChanges();
    expect(host.querySelector('app-reaction-picker')).not.toBeNull();
    expect(listener).not.toHaveBeenCalled();
    expect(threadOpened).not.toHaveBeenCalled();
  });
});
