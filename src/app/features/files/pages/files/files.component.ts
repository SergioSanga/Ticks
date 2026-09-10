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
    return this.store.files().find(file => file.id === fileId)?.url ?? null;
  }

  openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }
}
