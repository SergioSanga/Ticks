import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ComposerAttachmentsComponent } from './composer-attachments.component';
import { PendingAttachment } from '../../../../models';

const attachment = (overrides: Partial<PendingAttachment> = {}): PendingAttachment => ({
  localId: 'local-1',
  name: 'photo.png',
  size: 2048,
  mimeType: 'image/png',
  percent: 100,
  fileItemId: 'file-1',
  error: null,
  previewUrl: null,
  ...overrides,
});

describe('ComposerAttachmentsComponent', () => {
  let fixture: ComponentFixture<ComposerAttachmentsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ComposerAttachmentsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(ComposerAttachmentsComponent);
  });

  const render = (attachments: readonly PendingAttachment[]): HTMLElement => {
    fixture.componentRef.setInput('attachments', attachments);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  };

  it('lists one entry per attachment with its formatted size', () => {
    const host = render([attachment(), attachment({ localId: 'local-2', name: 'doc.pdf' })]);

    expect(host.querySelectorAll('.attachments__item').length).toBe(2);
    expect(host.textContent).toContain('photo.png');
    expect(host.textContent).toContain('2 KB');
  });

  it('shows a progress bar only while the upload is in flight', () => {
    const uploading = render([attachment({ fileItemId: null, percent: 40 })]);
    const bar = uploading.querySelector<HTMLElement>('.attachments__progress-bar');
    expect(bar?.style.width).toBe('40%');

    const finished = render([attachment()]);
    expect(finished.querySelector('.attachments__progress')).toBeNull();
  });

  it('shows the error and a retry button when the upload failed', () => {
    const host = render([attachment({ fileItemId: null, error: 'Falló la subida' })]);

    expect(host.textContent).toContain('Falló la subida');
    expect(host.querySelector('[aria-label="Reintentar photo.png"]')).not.toBeNull();
    expect(host.querySelector('.attachments__progress')).toBeNull();
  });

  it('emits the local id when removing an attachment', () => {
    const host = render([attachment()]);
    const removed: string[] = [];
    fixture.componentInstance.removed.subscribe(id => removed.push(id));

    host.querySelector<HTMLButtonElement>('[aria-label="Quitar photo.png"]')?.click();

    expect(removed).toEqual(['local-1']);
  });

  it('emits the local id when retrying a failed attachment', () => {
    const host = render([attachment({ fileItemId: null, error: 'Falló la subida' })]);
    const retried: string[] = [];
    fixture.componentInstance.retried.subscribe(id => retried.push(id));

    host.querySelector<HTMLButtonElement>('[aria-label="Reintentar photo.png"]')?.click();

    expect(retried).toEqual(['local-1']);
  });

  it('renders a thumbnail when a preview is available', () => {
    const host = render([attachment({ previewUrl: 'blob:preview' })]);

    expect(host.querySelector<HTMLImageElement>('.attachments__image')?.src).toContain(
      'blob:preview'
    );
  });
});
