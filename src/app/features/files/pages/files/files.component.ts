import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DestroyRef } from '@angular/core';
import { toObservable, toSignal, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { BannerComponent } from '../../../../shared/components/banner/banner.component';
import { FilesSidebarComponent } from '../../components/files-sidebar/files-sidebar.component';
import { FileCardComponent } from '../../components/file-card/file-card.component';
import { FileDetailPanelComponent } from '../../components/file-detail-panel/file-detail-panel.component';
import { AvatarColor, RailDestination } from '../../../workspace/models/chat-view.model';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { FileService } from '../../../../core/services/file.service';
import { FileEntry, FileItemDto, isFile, isFolder } from '../../../../models';
import { FULL_ROUTES } from '../../../../core/constants';
import { FileUtils, TextUtils } from '../../../../utils';
import { FILE_CATEGORIES, FILE_FILTERS } from '../../data/file-nav';
import {
  FileCard,
  FileCategory,
  FileFilter,
  FileViewMode,
  FolderCard,
  WorkspaceFilesState,
} from '../../models/file-view.model';
import { matchesCategory } from '../../utils/file-classify.util';

const FILES_ERROR = 'No se pudieron cargar los archivos del workspace.';
const IDLE: WorkspaceFilesState = { loading: false, error: null, items: [] };
const LOADING: WorkspaceFilesState = { loading: true, error: null, items: [] };
const FAILED: WorkspaceFilesState = { loading: false, error: FILES_ERROR, items: [] };
const RECENT_DAYS = 7;

@Component({
  selector: 'app-files',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    UserHeaderComponent,
    WorkspaceRailComponent,
    BannerComponent,
    FilesSidebarComponent,
    FileCardComponent,
    FileDetailPanelComponent,
  ],
  templateUrl: './files.component.html',
  styleUrl: './files.component.scss',
})
export class FilesComponent implements OnInit {
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);
  private readonly fileService = inject(FileService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly fileInputRef = viewChild<ElementRef<HTMLInputElement>>('fileInput');

  private readonly retryTick = signal(0);

  protected readonly railItems = RAIL_ITEMS;
  protected readonly activeRail = RailDestination.Files;
  protected readonly filters = FILE_FILTERS;
  protected readonly categories = FILE_CATEGORIES;
  protected readonly ViewMode = FileViewMode;

  protected readonly activeFilter = signal<FileFilter>(FileFilter.All);
  protected readonly activeCategory = signal<FileCategory | null>(null);
  protected readonly activeFolderId = signal<string | null>(null);
  protected readonly query = signal('');
  protected readonly viewMode = signal<FileViewMode>(FileViewMode.Grid);
  protected readonly selectedId = signal<string | null>(null);
  protected readonly uploadError = signal<string | null>(null);

  protected readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    return {
      name,
      initial: name.trim().charAt(0).toUpperCase() || 'W',
      memberCount: ws?.memberCount ?? 0,
    };
  });

  protected readonly profile = computed(() => ({
    initials: TextUtils.initialsOf(this.authStore.user()?.name ?? ''),
    color: AvatarColor.Blurple,
  }));

  private readonly request = computed(() => ({
    workspaceId: this.workspaceStore.selectedWorkspace()?.id ?? null,
    tick: this.retryTick(),
  }));

  private readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ workspaceId }) => {
        if (!workspaceId) {
          return of(IDLE);
        }
        return this.fileService.listByWorkspace(workspaceId).pipe(
          map(items => ({ loading: false, error: null, items }) as WorkspaceFilesState),
          catchError(() => of(FAILED)),
          startWith(LOADING)
        );
      })
    ),
    { initialValue: IDLE }
  );

  protected readonly loading = computed(() => this.state().loading);
  protected readonly error = computed(() => this.state().error);

  private readonly allFiles = computed(() => this.state().items.filter(isFile));
  private readonly allFolders = computed(() => this.state().items.filter(isFolder));

  protected readonly folders = computed<FolderCard[]>(() =>
    this.allFolders().map(folder => ({
      id: folder.id,
      name: folder.name,
      fileCount: this.allFiles().filter(file => file.parentId === folder.id).length,
    }))
  );

  private readonly visibleFiles = computed<FileEntry[]>(() => {
    const folderId = this.activeFolderId();
    const category = this.activeCategory();
    const search = this.query().trim().toLowerCase();
    const userId = this.authStore.user()?.id ?? '';

    return this.allFiles().filter(file => {
      if (folderId && file.parentId !== folderId) {
        return false;
      }
      if (category && !matchesCategory(file, category)) {
        return false;
      }
      if (search && !file.name.toLowerCase().includes(search)) {
        return false;
      }
      if (!folderId && !category) {
        return this.matchesFilter(file, userId);
      }
      return true;
    });
  });

  protected readonly cards = computed<FileCard[]>(() =>
    this.visibleFiles().map(file => ({
      id: file.id,
      name: file.name,
      size: FileUtils.formatSize(file.fileSize),
      date: this.shortDate(file.createdAt),
      tone: FileUtils.toneFor(file.mimeType),
      extension: FileUtils.extensionFor(file.name),
      isImage: FileUtils.isImage(file.mimeType),
      favorite: file.favorite,
    }))
  );

  protected readonly totalLabel = computed(() => {
    const count = this.visibleFiles().length;
    const bytes = this.visibleFiles().reduce((sum, file) => sum + file.fileSize, 0);
    return `${count} ${count === 1 ? 'archivo' : 'archivos'} · ${FileUtils.formatSize(bytes)} usados`;
  });

  protected readonly selectedFile = computed<FileEntry | null>(
    () => this.allFiles().find(file => file.id === this.selectedId()) ?? null
  );

  protected readonly countFor = computed(() => (filter: FileFilter) => {
    const userId = this.authStore.user()?.id ?? '';
    return this.allFiles().filter(file => this.matchesFilter(file, userId, filter)).length;
  });

  protected readonly countForCategory = computed(
    () => (category: FileCategory) =>
      this.allFiles().filter(file => matchesCategory(file, category)).length
  );

  ngOnInit(): void {
    void this.workspaceStore.loadWorkspaces();
  }

  protected onFilterSelected(filter: FileFilter): void {
    this.activeFilter.set(filter);
    this.activeCategory.set(null);
    this.activeFolderId.set(null);
  }

  protected onCategorySelected(category: FileCategory): void {
    this.activeCategory.set(this.activeCategory() === category ? null : category);
    this.activeFolderId.set(null);
  }

  protected onFolderSelected(folderId: string): void {
    this.activeFolderId.set(this.activeFolderId() === folderId ? null : folderId);
    this.activeCategory.set(null);
  }

  protected onOpenFile(fileId: string): void {
    this.selectedId.set(this.selectedId() === fileId ? null : fileId);
  }

  protected previewUrlOf(fileId: string): string | null {
    return this.allFiles().find(file => file.id === fileId)?.url ?? null;
  }

  protected uploaderNameOf(file: FileEntry): string {
    return file.createdBy === this.authStore.user()?.id ? 'Tú' : '';
  }

  protected openFilePicker(): void {
    this.fileInputRef()?.nativeElement.click();
  }

  protected onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const picked = Array.from(input.files ?? []);
    input.value = '';
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!picked.length || !workspaceId) {
      return;
    }
    this.uploadError.set(null);
    for (const file of picked) {
      this.fileService
        .upload(workspaceId, file, this.activeFolderId() ?? undefined)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: progress => {
            if (progress.item) {
              this.retryTick.update(tick => tick + 1);
            }
          },
          error: () => this.uploadError.set(`No se pudo subir ${file.name}.`),
        });
    }
  }

  protected onDelete(fileId: string): void {
    this.fileService
      .delete(fileId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.selectedId.set(null);
          this.retryTick.update(tick => tick + 1);
        },
        error: () => this.uploadError.set('No se pudo eliminar el archivo.'),
      });
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  protected retry(): void {
    this.retryTick.update(tick => tick + 1);
  }

  private matchesFilter(file: FileItemDto, userId: string, filter = this.activeFilter()): boolean {
    if (filter === FileFilter.Starred) {
      return file.favorite;
    }
    if (filter === FileFilter.Mine) {
      return file.createdBy === userId;
    }
    if (filter === FileFilter.Shared) {
      return file.createdBy !== userId;
    }
    if (filter === FileFilter.Recent) {
      const days = (Date.now() - new Date(file.createdAt).getTime()) / 86_400_000;
      return days <= RECENT_DAYS;
    }
    return true;
  }

  private shortDate(iso: string): string {
    return new Date(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' });
  }
}
