import { Workspace } from '../../../../models';
import { ResponsiveSidebarComponent } from '../../../../shared/components/responsive-sidebar/responsive-sidebar.component';
import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnInit,
  computed,
  inject,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, merge, of, scan, startWith, switchMap } from 'rxjs';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { BannerComponent } from '../../../../shared/components/banner/banner.component';
import { TableComponent } from '../../../../shared/components/table/table.component';
import { TableColumn } from '../../../../shared/components/table/table.model';
import { FilesSidebarComponent } from '../../components/files-sidebar/files-sidebar.component';
import { FileCardComponent } from '../../components/file-card/file-card.component';
import { FileDetailPanelComponent } from '../../components/file-detail-panel/file-detail-panel.component';
import { AvatarColor, RailDestination } from '../../../workspace/models/chat-view.model';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { FilesStore } from '../../store/files.store';
import { AttachmentUrlService } from '../../services/attachment-url.service';
import { FULL_ROUTES } from '../../../../core/constants';
import { TextUtils } from '../../../../utils';
import { FileViewMode } from '../../models/file-view.model';
import {
  toFileCards,
  toFolderCards,
  toTableRows,
  toTotalLabel,
} from '../../utils/file-view.mapper';

@Component({
  selector: 'app-files',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ResponsiveSidebarComponent,
    UserHeaderComponent,
    WorkspaceRailComponent,
    BannerComponent,
    FilesSidebarComponent,
    FileCardComponent,
    FileDetailPanelComponent,
    TableComponent,
  ],
  templateUrl: './files.component.html',
  styleUrl: './files.component.scss',
})
export class FilesComponent implements OnInit {
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly fileInputRef = viewChild<ElementRef<HTMLInputElement>>('fileInput');
  private readonly attachments = inject(AttachmentUrlService);

  readonly store = inject(FilesStore);

  readonly railItems = RAIL_ITEMS;
  readonly activeRail = RailDestination.Files;
  readonly ViewMode = FileViewMode;

  readonly tableColumns: TableColumn[] = [
    { id: 'name', label: 'Nombre' },
    { id: 'type', label: 'Tipo' },
    { id: 'size', label: 'Tamaño', align: 'right' },
    { id: 'date', label: 'Fecha', align: 'right' },
  ];

  protected readonly workspaces = computed(() => this.workspaceStore.workspaces());
  protected readonly selectedWorkspaceId = computed(
    () => this.workspaceStore.selectedWorkspace()?.id ?? null
  );

  readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    return {
      name,
      initial: name.trim().charAt(0).toUpperCase() || 'W',
      memberCount: ws?.memberCount ?? 0,
    };
  });

  readonly profile = computed(() => ({
    initials: TextUtils.initialsOf(this.authStore.user()?.name ?? ''),
    color: AvatarColor.Blurple,
  }));

  readonly folders = computed(() => toFolderCards(this.store.folders(), this.store.files()));
  readonly cards = computed(() => toFileCards(this.store.visibleFiles()));
  readonly tableRows = computed(() =>
    toTableRows(this.store.visibleFiles(), this.store.selectedId())
  );
  readonly totalLabel = computed(() => toTotalLabel(this.store.visibleFiles()));

  private readonly previewUrls = toSignal(
    toObservable(this.cards).pipe(
      switchMap(fileCards => {
        if (!fileCards.length) {
          return of<ReadonlyMap<string, string | null>>(new Map());
        }
        const lookups = fileCards.map(card =>
          this.attachments.resolve(card.id).pipe(
            map(resolved => [card.id, resolved.url] as const),
            catchError(() => of([card.id, null] as const))
          )
        );
        return merge(...lookups).pipe(
          scan<readonly [string, string | null], ReadonlyMap<string, string | null>>(
            (acc, [id, url]) => new Map(acc).set(id, url),
            new Map()
          ),
          startWith<ReadonlyMap<string, string | null>>(new Map())
        );
      })
    ),
    { initialValue: new Map<string, string | null>() }
  );

  async ngOnInit(): Promise<void> {
    await this.workspaceStore.loadWorkspaces();
    await this.store.load();
  }

  openFilePicker(): void {
    this.fileInputRef()?.nativeElement.click();
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const picked = Array.from(input.files ?? []);
    input.value = '';
    void this.store.upload(picked);
  }

  previewUrlOf(fileId: string): string | null {
    return this.previewUrls().get(fileId) ?? null;
  }

  openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  protected async onWorkspaceSelected(workspace: Workspace): Promise<void> {
    this.workspaceStore.setSelectedWorkspace(workspace);
    await this.store.load();
  }
}
