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

    await TestBed.configureTestingModule({
      imports: [MessageItemComponent],
      providers: [{ provide: MessageStore, useValue: { toggleReaction, threadRoot: () => null } }],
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
});
