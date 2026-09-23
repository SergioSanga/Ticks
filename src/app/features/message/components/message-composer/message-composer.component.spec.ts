import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Subject, of, throwError } from 'rxjs';
import { ComposerSubmit, MessageComposerComponent } from './message-composer.component';
import { MessageStore } from '../../store/message.store';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { FileService } from '../../../files/services/file.service';
import { FileItemDto, FileItemType, FileUploadProgress } from '../../../../models';
import { I18nService } from '../../../../core/services/i18n.service';

const uploaded = (id: string): FileItemDto => ({
  id,
  workspaceId: 'workspace-1',
  parentId: null,
  type: FileItemType.File,
  name: 'photo.png',
  createdBy: 'user-1',
  favorite: false,
  fileSize: 2048,
  mimeType: 'image/png',
  url: 'https://s3/photo.png',
});

const pngFile = (name = 'photo.png', size?: number): File => {
  const file = new File(['x'], name, { type: 'image/png' });
  if (size !== undefined) {
    Object.defineProperty(file, 'size', { value: size });
  }
  return file;
};

describe('MessageComposerComponent', () => {
  let fixture: ComponentFixture<MessageComposerComponent>;
  let component: MessageComposerComponent;
  let host: HTMLElement;
  let uploadSpy: jest.Mock;
  let deleteSpy: jest.Mock;

  beforeEach(async () => {
    uploadSpy = jest.fn();
    deleteSpy = jest.fn().mockReturnValue(of(undefined));

    global.URL.createObjectURL = jest.fn(() => 'blob:preview');
    global.URL.revokeObjectURL = jest.fn();

    await TestBed.configureTestingModule({
      imports: [MessageComposerComponent],
      providers: [
        { provide: FileService, useValue: { upload: uploadSpy, delete: deleteSpy } },
        {
          provide: WorkspaceStore,
          useValue: { selectedWorkspace: () => ({ id: 'workspace-1' }) },
        },
        {
          provide: MessageStore,
          useValue: { workspaceMembers: () => [{ userId: 'ada', name: 'Ada', username: 'ada' }] },
        },
        {
          provide: I18nService,
          useValue: {
            translate: (key: string): string =>
              ({
                'chat.typing.one': 'está escribiendo…',
                'chat.typing.many': 'están escribiendo…',
              })[key] ?? key,
            currentLanguage: () => 'es',
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(MessageComposerComponent);
    fixture.componentRef.setInput('channelName', 'general');
    component = fixture.componentInstance;
    fixture.detectChanges();
    host = fixture.nativeElement as HTMLElement;
  });

  const pick = (files: File[]): void => {
    const input = host.querySelector<HTMLInputElement>('input[type="file"]');
    if (!input) {
      throw new Error('file input not rendered');
    }
    Object.defineProperty(input, 'files', { value: files, configurable: true });
    input.dispatchEvent(new Event('change'));
    fixture.detectChanges();
  };

  const chips = (): NodeListOf<HTMLElement> => host.querySelectorAll('.attachments__item');
  const sendButton = (): HTMLButtonElement =>
    host.querySelector<HTMLButtonElement>('.composer__send') as HTMLButtonElement;
  const errorText = (): string => host.querySelector('.composer__attach-error')?.textContent ?? '';

  it('uploads a picked file and shows it in the tray', () => {
    uploadSpy.mockReturnValue(of<FileUploadProgress>({ percent: 100, item: uploaded('file-1') }));

    pick([pngFile()]);

    expect(uploadSpy).toHaveBeenCalledWith('workspace-1', expect.any(File));
    expect(chips().length).toBe(1);
    expect(host.textContent).toContain('photo.png');
  });

  it('keeps the send button disabled while an upload is in flight', () => {
    const progress = new Subject<FileUploadProgress>();
    uploadSpy.mockReturnValue(progress);

    pick([pngFile()]);
    expect(sendButton().disabled).toBe(true);

    progress.next({ percent: 100, item: uploaded('file-1') });
    progress.complete();
    fixture.detectChanges();

    expect(sendButton().disabled).toBe(false);
  });

  it('surfaces the failure and offers a retry when an upload fails', () => {
    uploadSpy.mockReturnValue(throwError(() => new Error('network down')));

    pick([pngFile()]);

    expect(host.textContent).toContain('network down');
    expect(host.querySelector('[aria-label="Reintentar photo.png"]')).not.toBeNull();
  });

  it('rejects a file larger than the allowed size', () => {
    pick([pngFile('huge.png', 200 * 1024 * 1024)]);

    expect(uploadSpy).not.toHaveBeenCalled();
    expect(chips().length).toBe(0);
    expect(errorText()).toContain('supera el límite');
  });

  it('caps the number of attachments per message', () => {
    uploadSpy.mockReturnValue(of<FileUploadProgress>({ percent: 100, item: uploaded('file-1') }));

    pick(Array.from({ length: 12 }, (_, i) => pngFile(`photo-${i}.png`)));

    expect(chips().length).toBe(10);
    expect(errorText()).toContain('Máximo 10');
  });

  it('emits the uploaded ids on submit and clears the tray', () => {
    uploadSpy.mockReturnValue(of<FileUploadProgress>({ percent: 100, item: uploaded('file-1') }));
    pick([pngFile()]);

    const emitted: ComposerSubmit[] = [];
    component.send.subscribe(value => emitted.push(value));
    sendButton().click();
    fixture.detectChanges();

    expect(emitted).toEqual([{ content: '', fileItemIds: ['file-1'] }]);
    expect(chips().length).toBe(0);
  });

  it('deletes the stored file when the user removes an attachment', () => {
    uploadSpy.mockReturnValue(of<FileUploadProgress>({ percent: 100, item: uploaded('file-1') }));
    pick([pngFile()]);

    host.querySelector<HTMLButtonElement>('[aria-label="Quitar photo.png"]')?.click();
    fixture.detectChanges();

    expect(deleteSpy).toHaveBeenCalledWith('file-1');
    expect(chips().length).toBe(0);
  });

  it('does not upload when no workspace is selected', async () => {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [MessageComposerComponent],
      providers: [
        { provide: FileService, useValue: { upload: uploadSpy, delete: deleteSpy } },
        { provide: WorkspaceStore, useValue: { selectedWorkspace: () => null } },
        { provide: MessageStore, useValue: { workspaceMembers: () => [] } },
        {
          provide: I18nService,
          useValue: {
            translate: (key: string): string => key,
            currentLanguage: () => 'es',
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(MessageComposerComponent);
    fixture.componentRef.setInput('channelName', 'general');
    fixture.detectChanges();
    host = fixture.nativeElement as HTMLElement;

    pick([pngFile()]);

    expect(uploadSpy).not.toHaveBeenCalled();
    expect(errorText()).toContain('workspace');
  });

  it('shows a single typing user with the singular verb', () => {
    fixture.componentRef.setInput('typingNames', ['Ana']);
    fixture.detectChanges();

    const el = host.querySelector('.composer__typing');
    expect(el?.textContent).toContain('Ana');
    expect(el?.textContent).toContain('está escribiendo…');
  });

  it('shows multiple typing users joined by y with the plural verb', () => {
    fixture.componentRef.setInput('typingNames', ['Ana', 'Carlos']);
    fixture.detectChanges();

    const el = host.querySelector('.composer__typing');
    expect(el?.textContent).toContain('Ana y Carlos');
    expect(el?.textContent).toContain('están escribiendo…');
  });

  it('hides the indicator when no one is typing', () => {
    fixture.detectChanges();
    expect(host.querySelector('.composer__typing')).toBeNull();
  });

  it('emits typing on editor input', () => {
    const emitted = jest.fn();
    component.typing.subscribe(emitted);

    const editor = host.querySelector<HTMLElement>('.composer__editor');
    if (!editor) {
      throw new Error('editor not rendered');
    }
    editor.textContent = 'hola';
    editor.dispatchEvent(new Event('input'));

    expect(emitted).toHaveBeenCalledTimes(1);
  });

  function enterText(text: string): HTMLElement {
    const editor = host.querySelector<HTMLElement>('[contenteditable="true"]')!;
    editor.textContent = text;
    const range = document.createRange();
    range.selectNodeContents(editor);
    range.collapse(false);
    if (editor.firstChild) range.setStart(editor.firstChild, text.length);
    window.getSelection()!.removeAllRanges();
    window.getSelection()!.addRange(range);
    editor.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    return editor;
  }

  it('selects a mention after text without duplicating @ and keeps the suffix', () => {
    const editor = enterText('hello @ad suffix');
    const range = document.createRange();
    range.setStart(editor.firstChild!, 9);
    range.collapse(true);
    window.getSelection()!.removeAllRanges();
    window.getSelection()!.addRange(range);
    editor.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    host.querySelector<HTMLButtonElement>('.mention-suggestions__button')!.click();
    fixture.detectChanges();
    expect(editor.textContent).toBe('hello @ada\u00a0 suffix');
    expect(window.getSelection()!.anchorNode?.textContent).toBe('\u00a0');
    expect(sendButton().disabled).toBe(false);
  });

  it('does not send on Shift+Enter, IME confirmation or repeated keydown', () => {
    const send = jest.fn();
    component.send.subscribe(send);
    const editor = enterText('draft');
    for (const options of [{ shiftKey: true }, { isComposing: true }, { repeat: true }]) {
      editor.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', ...options }));
    }
    expect(send).not.toHaveBeenCalled();
    expect(editor.textContent).toBe('draft');
  });

  it('emits formatted content once even when submission is reentrant', () => {
    const editor = enterText('message');
    editor.innerHTML = '<b>bold <i>italic</i></b><br>next';
    editor.dispatchEvent(new Event('input'));
    const emitted: ComposerSubmit[] = [];
    component.send.subscribe(value => {
      emitted.push(value);
      editor.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    });
    editor.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter' }));
    expect(emitted).toEqual([{ content: '**bold *italic***\nnext', fileItemIds: [] }]);
    expect(editor.textContent).toBe('');
  });

  it('inserts plain clipboard text once', () => {
    const editor = enterText('before');
    const exec = jest.fn();
    Object.defineProperty(document, 'execCommand', { configurable: true, value: exec });
    const event = new Event('paste', { bubbles: true, cancelable: true });
    Object.defineProperty(event, 'clipboardData', { value: { getData: () => '<b>clipboard</b>' } });
    editor.dispatchEvent(event);
    expect(exec).toHaveBeenCalledTimes(1);
    expect(exec).toHaveBeenCalledWith('insertText', false, '<b>clipboard</b>');
  });
});
