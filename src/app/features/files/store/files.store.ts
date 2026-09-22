import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom, lastValueFrom } from 'rxjs';
import { FileEntry, FileItemDto, isFile, isFolder } from '../../../models';
import { FileUtils, MAX_ATTACHMENT_BYTES } from '../../../utils';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { AuthStore } from '../../auth/store/auth.store';
import { FileService } from '../services/file.service';
import { FileCategory, FileFilter, FileNavItem, FileViewMode } from '../models/file-view.model';
import { FILE_CATEGORIES, FILE_FILTERS } from '../data/file-nav';
import { matchesCategory } from '../utils/file-classify.util';
import { filterFiles, matchesFilter } from '../utils/file-filter.util';

const LOAD_ERROR = 'No se pudieron cargar los archivos del workspace.';
const UPLOAD_ERROR = 'No se pudo subir el archivo.';
const DOWNLOAD_ERROR = 'No se pudo descargar el archivo.';
const DELETE_ERROR = 'No se pudo eliminar el archivo.';

export interface FilesState {
  readonly items: readonly FileItemDto[];
  readonly activeFilter: FileFilter;
  readonly activeCategory: FileCategory | null;
  readonly activeFolderId: string | null;
  readonly query: string;
  readonly viewMode: FileViewMode;
  readonly selectedId: string | null;
  readonly downloadingId: string | null;
  readonly isLoading: boolean;
  readonly error: string | null;
  readonly actionError: string | null;
}

const initialFilesState: FilesState = {
  items: [],
  activeFilter: FileFilter.All,
  activeCategory: null,
  activeFolderId: null,
  query: '',
  viewMode: FileViewMode.Grid,
  selectedId: null,
  downloadingId: null,
  isLoading: false,
  error: null,
  actionError: null,
};

export const FilesStore = signalStore(
  { providedIn: 'root' },
  withState(initialFilesState),
  withComputed((store, authStore = inject(AuthStore)) => {
    const files = computed(() => store.items().filter(isFile));

    return {
      files,
      folders: computed(() => store.items().filter(isFolder)),
      visibleFiles: computed(() =>
        filterFiles(files(), {
          folderId: store.activeFolderId(),
          category: store.activeCategory(),
          search: store.query().trim().toLowerCase(),
          filter: store.activeFilter(),
          userId: authStore.user()?.id ?? '',
        })
      ),
      selectedFile: computed(() => files().find(file => file.id === store.selectedId()) ?? null),
      filterItems: computed<FileNavItem<FileFilter>[]>(() => {
        const userId = authStore.user()?.id ?? '';
        return FILE_FILTERS.map(option => ({
          ...option,
          count: files().filter(file => matchesFilter(file, option.id, userId)).length,
        }));
      }),
      categoryItems: computed<FileNavItem<FileCategory>[]>(() =>
        FILE_CATEGORIES.map(option => ({
          ...option,
          count: files().filter(file => matchesCategory(file, option.id)).length,
        }))
      ),
    };
  }),
  withMethods(
    (
      store,
      fileService = inject(FileService),
      workspaceStore = inject(WorkspaceStore),
      authStore = inject(AuthStore)
    ) => {
      const workspaceId = (): string | undefined => workspaceStore.selectedWorkspace()?.id;

      const load = async (): Promise<void> => {
        const wsId = workspaceId();
        if (!wsId) {
          return;
        }
        patchState(store, { isLoading: true, error: null });
        try {
          const items = await firstValueFrom(fileService.listByWorkspace(wsId));
          patchState(store, { items, isLoading: false });
        } catch {
          patchState(store, { items: [], isLoading: false, error: LOAD_ERROR });
        }
      };

      return {
        load,

        setFilter(filter: FileFilter): void {
          patchState(store, { activeFilter: filter, activeCategory: null, activeFolderId: null });
        },

        setCategory(category: FileCategory): void {
          patchState(store, {
            activeCategory: store.activeCategory() === category ? null : category,
            activeFolderId: null,
          });
        },

        setFolder(folderId: string): void {
          patchState(store, {
            activeFolderId: store.activeFolderId() === folderId ? null : folderId,
            activeCategory: null,
          });
        },

        setQuery(query: string): void {
          patchState(store, { query });
        },

        setViewMode(viewMode: FileViewMode): void {
          patchState(store, { viewMode });
        },

        toggleSelection(fileId: string | null): void {
          patchState(store, {
            selectedId: fileId && store.selectedId() !== fileId ? fileId : null,
          });
        },

        clearActionError(): void {
          patchState(store, { actionError: null });
        },

        async upload(files: readonly File[]): Promise<void> {
          const wsId = workspaceId();
          if (!wsId || !files.length) {
            return;
          }
          patchState(store, { actionError: null });
          const parentId = store.activeFolderId() ?? undefined;

          for (const file of files) {
            if (file.size > MAX_ATTACHMENT_BYTES) {
              patchState(store, {
                actionError: `${file.name} supera el límite de ${FileUtils.formatSize(MAX_ATTACHMENT_BYTES)}.`,
              });
              continue;
            }
            try {
              await lastValueFrom(fileService.upload(wsId, file, parentId));
            } catch {
              patchState(store, { actionError: `${UPLOAD_ERROR} (${file.name})` });
            }
          }
          await load();
        },

        async download(fileId: string): Promise<void> {
          patchState(store, { downloadingId: fileId, actionError: null });
          try {
            const file = store.items().find(item => item.id === fileId && isFile(item));
            const blob = await firstValueFrom(fileService.getDownloadBlob(fileId));
            patchState(store, { downloadingId: null });
            FileUtils.downloadBlob(blob, file?.name ?? 'file');
          } catch {
            patchState(store, { downloadingId: null, actionError: DOWNLOAD_ERROR });
          }
        },

        async remove(fileId: string): Promise<void> {
          patchState(store, { actionError: null });
          try {
            await firstValueFrom(fileService.delete(fileId));
            patchState(store, { selectedId: null });
            await load();
          } catch {
            patchState(store, { actionError: DELETE_ERROR });
          }
        },

        uploaderNameOf(file: FileEntry): string {
          return file.createdBy === authStore.user()?.id ? 'Tú' : '';
        },
      };
    }
  )
);
