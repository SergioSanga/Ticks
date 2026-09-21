import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Subject, of } from 'rxjs';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { FileUploadProgress } from '../../../models';
import { FileService } from '../services/file.service';
import { FilesStore } from './files.store';

describe('FilesStore upload', () => {
  it('waits for the upload response before reloading the file list', async () => {
    const progress = new Subject<FileUploadProgress>();
    const fileService = {
      upload: jest.fn().mockReturnValue(progress),
      listByWorkspace: jest.fn().mockReturnValue(of([])),
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: FileService, useValue: fileService },
        { provide: AuthStore, useValue: { user: signal({ id: 'user-1' }) } },
        { provide: WorkspaceStore, useValue: { selectedWorkspace: signal({ id: 'workspace-1' }) } },
      ],
    });
    const store = TestBed.inject(FilesStore);
    const upload = store.upload([new File(['content'], 'test.txt')]);
    progress.next({ percent: 25, item: null });
    await Promise.resolve();
    expect(fileService.listByWorkspace).not.toHaveBeenCalled();
    expect(progress.observed).toBe(true);
    progress.next({ percent: 100, item: null });
    progress.complete();
    await upload;
    expect(fileService.listByWorkspace).toHaveBeenCalledWith('workspace-1');
  });
});
