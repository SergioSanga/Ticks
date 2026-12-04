import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { WorkspaceMemberDto } from '../../models/message-dto.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { TextUtils } from '../../../../utils';

@Component({
  selector: 'app-mention-suggestions',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent],
  templateUrl: './mention-suggestions.component.html',
  styleUrl: './mention-suggestions.component.scss',
  host: { class: 'mention-suggestions' },
})
export class MentionSuggestionsComponent {
  readonly members = input.required<readonly WorkspaceMemberDto[]>();
  readonly activeIndex = input.required<number>();
  readonly selected = output<WorkspaceMemberDto>();
  readonly closed = output<void>();

  protected readonly AvatarColor = AvatarColor;

  protected initialsOf(member: WorkspaceMemberDto): string {
    return TextUtils.initialsOf(member.name || member.username);
  }
}
