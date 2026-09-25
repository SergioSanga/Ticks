import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { MessageSearchComponent } from './message-search.component';
import { MessageSearchStore } from '../../store/message-search.store';
import { MessageAuthorFilter, MessageSearchResult } from '../../models/message-search.model';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';

describe('MessageSearchComponent', () => {
  let fixture: ComponentFixture<MessageSearchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MessageSearchComponent],
      providers: [provideHttpClient(), provideRouter([])],
    }).compileComponents();

    TestBed.inject(MessageSearchStore).clear();
    fixture = TestBed.createComponent(MessageSearchComponent);
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('restores filters from the URL when the component is recreated', async () => {
    const router = TestBed.inject(Router);
    await router.navigate([], {
      queryParams: {
        q: 'hello',
        channel: 'channel-123',
        from: '2026-09-01',
        to: '2026-09-10',
        author: 'me',
      },
    });
    fixture.destroy();
    fixture = TestBed.createComponent(MessageSearchComponent);
    fixture.detectChanges();
    const store = TestBed.inject(MessageSearchStore);
    expect(store.query()).toBe('hello');
    expect(store.channel()).toBe('channel-123');
    expect(store.from()).toBe('2026-09-01');
    expect(store.to()).toBe('2026-09-10');
    expect(store.author()).toBe('me');
  });

  it('writes filters to the URL and clears them without dropping navigation parameters', async () => {
    const router = TestBed.inject(Router);
    await router.navigate([], { queryParams: { channelId: 'current' } });
    fixture.detectChanges();
    fixture.debugElement
      .query(By.css('input[name="from"]'))
      .triggerEventHandler('ngModelChange', '2026-09-01');
    await fixture.whenStable();
    expect(router.parseUrl(router.url).queryParams).toMatchObject({
      channelId: 'current',
      from: '2026-09-01',
    });
    fixture.debugElement
      .query(By.css('.message-search__filters button'))
      .triggerEventHandler('click', null);
    await fixture.whenStable();
    expect(router.parseUrl(router.url).queryParams).toEqual({ channelId: 'current' });
  });

  it('should render "Todos" and "Mis mensajes" toggle options', () => {
    const options = fixture.debugElement.queryAll(By.css('.syn-view-toggle__btn'));
    expect(options.length).toBe(2);
    expect(options[0].nativeElement.textContent).toContain('Todos');
    expect(options[1].nativeElement.textContent).toContain('Mis mensajes');
  });

  it('should switch author filter to "me" on toggle and reflect in store', () => {
    const store = TestBed.inject(MessageSearchStore);
    const buttons = fixture.debugElement.queryAll(By.css('.syn-view-toggle__btn'));
    buttons[1].triggerEventHandler('click', null);
    expect(store.author()).toBe('me' as MessageAuthorFilter);
  });

  it('should emit resultClicked with messageId and conversationId when result is clicked', () => {
    const emitSpy = jest.spyOn(fixture.componentInstance.resultClicked, 'emit');
    const mockMessage: MessageSearchResult = {
      id: 'msg-123',
      conversationId: 'channel-456',
      userId: 'user-1',
      workspaceId: 'ws-1',
      parentId: null,
      content: 'test message',
      messageType: 'TEXT' as const,
      edited: false,
      pinned: false,
      contentDeleted: false,
      createdAt: '2024-06-01T10:00:00.000Z',
      updatedAt: '2024-06-01T10:00:00.000Z',
      replyCount: 0,
      files: [],
      authorName: 'Juan',
      authorInitials: 'JN',
      authorColor: AvatarColor.Blurple,
    };

    fixture.componentInstance.onResultClick(mockMessage);

    expect(emitSpy).toHaveBeenCalledWith({ messageId: 'msg-123', conversationId: 'channel-456' });
  });

  it('renders Sparkles icon in the AI search toggle', () => {
    const aiToggle = fixture.nativeElement.querySelector('.message-search__ai-toggle');
    expect(aiToggle).toBeTruthy();
    expect(aiToggle.querySelector('app-ai-icon')).toBeTruthy();
  });

  it('renders loading spinner and message when loading in AI mode', () => {
    const searchStore = TestBed.inject(MessageSearchStore);
    searchStore.setMode('ai');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.message-search__ai-hint')).toBeTruthy();
  });
});
