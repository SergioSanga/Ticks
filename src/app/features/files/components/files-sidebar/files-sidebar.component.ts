import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import {
  FileCategory,
  FileFilter,
  FileNavItem,
  FolderCard,
} from '../../models/file-view.model';

@Component({
  selector: 'app-files-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './files-sidebar.component.html',
  styleUrl: './files-sidebar.component.scss',
  host: { class: 'files-sidebar' },
})
export class FilesSidebarComponent {
  readonly filters = input.required<readonly FileNavItem<FileFilter>[]>();
  readonly categories = input.required<readonly FileNavItem<FileCategory>[]>();
  readonly folders = input.required<readonly FolderCard[]>();
  readonly activeFilter = input.required<FileFilter>();
  readonly activeCategory = input<FileCategory | null>(null);
  readonly activeFolderId = input<string | null>(null);
  readonly query = input('');

  readonly filterSelected = output<FileFilter>();
  readonly categorySelected = output<FileCategory>();
  readonly folderSelected = output<string>();
  readonly queryChanged = output<string>();
  readonly uploadRequested = output<void>();

  onQueryInput(event: Event): void {
    this.queryChanged.emit((event.target as HTMLInputElement).value);
  }
}
