import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AvatarComponent } from '../avatar/avatar.component';
import {
  MemberAvatar,
  RailDestination,
  RailItem,
  WorkspaceSummary,
} from '../../models/chat-view.model';

@Component({
  selector: 'app-workspace-rail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule, AvatarComponent],
  templateUrl: './workspace-rail.component.html',
  styleUrl: './workspace-rail.component.scss',
  host: { class: 'rail' },
})
export class WorkspaceRailComponent {
  readonly workspace = input.required<WorkspaceSummary>();
  readonly items = input.required<readonly RailItem[]>();
  readonly activeId = input.required<RailDestination>();
  readonly profile = input.required<MemberAvatar>();

  readonly select = output<RailDestination>();
  readonly openProfile = output<void>();
}
