import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject, of, throwError } from 'rxjs';
import { MessageAttachmentsComponent } from './message-attachments.component';
import { AttachmentUrlService } from '../../../files/services/attachment-url.service';
import { ChatAttachment } from '../../models/chat-view.model';
import { AttachmentUrl } from '../../../../models';

const ready = (url: string): AttachmentUrl => ({ url, status: 'ready' });

const attachment = (overrides: Partial<ChatAttachment> = {}): ChatAttachment => ({
  fileItemId: 'file-1',
  fileName: 'photo.png',
  mimeType: 'image/png',
  fileSize: 2048,
  isImage: true,
  ...overrides,
});

describe('MessageAttachmentsComponent', () => {
  let fixture: ComponentFixture<MessageAttachmentsComponent>;
  let resolveSpy: jest.Mock;

  beforeEach(async () => {
    resolveSpy = jest.fn();

    await TestBed.configureTestingModule({
      imports: [MessageAttachmentsComponent],
      providers: [{ provide: AttachmentUrlService, useValue: { resolve: resolveSpy } }],
    }).compileComponents();

    fixture = TestBed.createComponent(MessageAttachmentsComponent);
  });

  const render = (attachments: readonly ChatAttachment[]): HTMLElement => {
    fixture.componentRef.setInput('attachments', attachments);
    fixture.detectChanges();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  };

  it('renders an image once its presigned url resolves', () => {
    resolveSpy.mockReturnValue(of(ready('https://s3/photo.png')));

    const host = render([attachment()]);

    expect(resolveSpy).toHaveBeenCalledWith('file-1');
    const image = host.querySelector<HTMLImageElement>('.attachment-list__image');
    expect(image?.src).toBe('https://s3/photo.png');
  });

  it('shows the file name and size under an image', () => {
    resolveSpy.mockReturnValue(of(ready('https://s3/photo.png')));

    const host = render([attachment()]);

    const caption = host.querySelector('.attachment-list__caption');
    expect(caption?.textContent).toContain('photo.png');
    expect(caption?.textContent).toContain('2 KB');
  });

  it('renders a named link with size for non-image files', () => {
    resolveSpy.mockReturnValue(of(ready('https://s3/report.pdf')));

    const host = render([
      attachment({
        fileItemId: 'file-2',
        fileName: 'report.pdf',
        mimeType: 'application/pdf',
        isImage: false,
      }),
    ]);

    expect(host.querySelector('.attachment-list__image')).toBeNull();
    expect(host.textContent).toContain('report.pdf');
    expect(host.textContent).toContain('2 KB');
    expect(host.querySelector<HTMLAnchorElement>('a')?.href).toBe('https://s3/report.pdf');
  });

  it('shows a placeholder while the url is pending', () => {
    resolveSpy.mockReturnValue(new Subject<AttachmentUrl>());

    const host = render([attachment()]);

    expect(host.textContent).toContain('Cargando');
    expect(host.querySelector('a')).toBeNull();
  });

  it('marks the attachment unavailable when resolution fails', () => {
    resolveSpy.mockReturnValue(throwError(() => new Error('gone')));

    const host = render([attachment()]);

    expect(host.textContent).toContain('No disponible');
    expect(host.querySelector('.attachment-list__link--failed')).not.toBeNull();
  });

  it('hides an attachment whose file no longer exists', () => {
    resolveSpy.mockReturnValue(of<AttachmentUrl>({ url: null, status: 'missing' }));

    const host = render([attachment()]);

    expect(host.textContent).not.toContain('photo.png');
    expect(host.querySelector('.attachment-list__item')).toBeNull();
  });

  it('keeps a transient failure visible so it is not mistaken for a deletion', () => {
    resolveSpy.mockReturnValue(of<AttachmentUrl>({ url: null, status: 'failed' }));

    const host = render([attachment()]);

    expect(host.textContent).toContain('photo.png');
    expect(host.textContent).toContain('No disponible');
  });

  it('resolves each attachment exactly once', () => {
    resolveSpy.mockReturnValue(of(ready('https://s3/photo.png')));

    render([attachment(), attachment({ fileItemId: 'file-2', fileName: 'other.png' })]);
    fixture.detectChanges();

    expect(resolveSpy).toHaveBeenCalledTimes(2);
    expect(resolveSpy.mock.calls.map(call => call[0])).toEqual(['file-1', 'file-2']);
  });
});
