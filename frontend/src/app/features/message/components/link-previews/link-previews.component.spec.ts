import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { AuthStore } from '../../../auth/store/auth.store';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { ChatMessage } from '../../models/chat-view.model';
import { LinkPreview } from '../../models/link-preview.model';
import { LinkPreviewPreferencesService } from '../../services/link-preview-preferences.service';
import { MessageService } from '../../services/message.service';
import { LinkPreviewsComponent } from './link-previews.component';

describe('LinkPreviewsComponent', () => {
  let fixture: ComponentFixture<LinkPreviewsComponent>;
  let host: HTMLElement;
  let response: Subject<LinkPreview[]>;
  let getLinkPreviews: jest.Mock;
  const user = signal({ id: 'user-1' });
  const message: ChatMessage = {
    id: 'message-1',
    conversationId: 'channel-1',
    workspaceId: 'workspace-1',
    body: 'https://example.com',
    time: '10:00',
    author: { name: 'Ada', initials: 'A', color: AvatarColor.Green },
  };
  const preview: LinkPreview = {
    url: 'https://example.com',
    title: 'Open Graph title',
    description: 'Page description',
    image: 'data:image/png;base64,iVBORw0KGgo=',
  };

  beforeEach(() => {
    localStorage.clear();
    user.set({ id: 'user-1' });
    response = new Subject<LinkPreview[]>();
    getLinkPreviews = jest.fn(() => response);
    TestBed.configureTestingModule({
      imports: [LinkPreviewsComponent],
      providers: [
        { provide: MessageService, useValue: { getLinkPreviews } },
        { provide: AuthStore, useValue: { user } },
      ],
    });
    fixture = TestBed.createComponent(LinkPreviewsComponent);
    fixture.componentRef.setInput('message', message);
    host = fixture.nativeElement;
    fixture.detectChanges();
  });

  it('loads asynchronously and renders Open Graph fields', () => {
    expect(host.querySelector('article')).toBeNull();
    expect(getLinkPreviews).toHaveBeenCalledWith('workspace-1', 'channel-1', 'message-1');
    response.next([preview]);
    fixture.detectChanges();
    expect(host.textContent).toContain(preview.title);
    expect(host.textContent).toContain(preview.description);
    expect(host.querySelector('img')?.getAttribute('src')).toBe(preview.image);
    expect(host.querySelector('a')?.rel).toBe('noopener noreferrer');
  });

  it('collapses and dismisses each preview without bubbling to the thread', () => {
    response.next([preview, { ...preview, url: 'https://example.org', title: 'Other title' }]);
    fixture.detectChanges();
    const bubbled = jest.fn();
    host.addEventListener('click', bubbled);
    host.querySelector<HTMLButtonElement>('[aria-label="Contraer vista previa"]')?.click();
    fixture.detectChanges();
    expect(host.querySelectorAll('.preview__link')).toHaveLength(1);
    host.querySelector<HTMLButtonElement>('[aria-label="Ocultar vista previa"]')?.click();
    fixture.detectChanges();
    expect(host.querySelectorAll('article')).toHaveLength(1);
    expect(bubbled).not.toHaveBeenCalled();
    const key = JSON.stringify(['user-1', 'workspace-1', 'channel-1', 'message-1', preview.url]);
    expect(new LinkPreviewPreferencesService().mode(key)).toBe('hidden');
    host.querySelector<HTMLButtonElement>('.preview-restore')?.click();
    fixture.detectChanges();
    expect(host.querySelectorAll('.preview__link')).toHaveLength(2);
  });

  it('keeps preferences isolated when another user signs in', () => {
    response.next([preview]);
    fixture.detectChanges();
    host.querySelector<HTMLButtonElement>('[aria-label="Ocultar vista previa"]')?.click();
    user.set({ id: 'user-2' });
    fixture.detectChanges();
    response.next([preview]);
    fixture.detectChanges();
    expect(host.querySelector('article')).not.toBeNull();
  });

  it('cancels stale requests on edits and ignores failures', () => {
    const stale = response;
    response = new Subject<LinkPreview[]>();
    fixture.componentRef.setInput('message', { ...message, body: 'https://example.org' });
    fixture.detectChanges();
    stale.next([preview]);
    fixture.detectChanges();
    expect(host.querySelector('article')).toBeNull();
    response.error(new Error('unavailable'));
    fixture.detectChanges();
    expect(host.querySelector('article')).toBeNull();
  });

  it('does not load external or failed images and escapes metadata', () => {
    response.next([
      { ...preview, title: '<script>alert(1)</script>', image: 'http://localhost/secret' },
    ]);
    fixture.detectChanges();
    expect(host.querySelector('script')).toBeNull();
    expect(host.querySelector('img')).toBeNull();
    response.next([preview]);
    fixture.detectChanges();
    host.querySelector('img')?.dispatchEvent(new Event('error'));
    fixture.detectChanges();
    expect(host.querySelector('img')).toBeNull();
    expect(host.textContent).toContain(preview.title);
  });
});
