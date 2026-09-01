import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Channel, ChannelMemberDetail } from '../../models/channel.model';

type DetailsTab = 'about' | 'members' | 'files' | 'media';

@Component({
  selector: 'app-channel-details-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe],
  templateUrl: './channel-details-panel.component.html',
  styleUrl: './channel-details-panel.component.scss',
})
export class ChannelDetailsPanelComponent {
  readonly open = input(false);
  readonly channel = input<Channel | null>(null);
  readonly members = input<readonly ChannelMemberDetail[]>([]);
  readonly isLoading = input(false);
  readonly isMember = input(true);
  readonly currentUserId = input<string>('');
  readonly workspaceName = input('');

  readonly closed = output<void>();
  readonly leaveRequested = output<void>();
  readonly deleteRequested = output<void>();
  readonly addMemberRequested = output<void>();

  readonly activeTab = signal<DetailsTab>('about');
  readonly memberSearchQuery = signal('');

  readonly tabs: { id: DetailsTab; label: string; count?: number }[] = [
    { id: 'about', label: 'Acerca de' },
    { id: 'members', label: 'Miembros' },
    { id: 'files', label: 'Archivos' },
    { id: 'media', label: 'Media' },
  ];

  readonly filteredMembers = computed(() => {
    const query = this.memberSearchQuery().toLowerCase();
    const all = this.members();
    if (!query) return all;
    return all.filter(
      m => m.name.toLowerCase().includes(query) || m.username.toLowerCase().includes(query)
    );
  });

  readonly adminMembers = computed(() =>
    this.filteredMembers().filter(m => m.role === 'OWNER' || m.role === 'ADMIN')
  );

  readonly regularMembers = computed(() =>
    this.filteredMembers().filter(m => m.role !== 'OWNER' && m.role !== 'ADMIN')
  );

  readonly memberTabLabel = computed(() => `Miembros ${this.members().length}`);

  readonly creatorName = computed(() => {
    const channel = this.channel();
    if (!channel) return '';
    const creator = this.members().find(m => m.userId === channel.createdBy);
    return creator?.name ?? '';
  });

  readonly isOwner = computed(() => {
    const channel = this.channel();
    if (!channel) return false;
    const me = this.members().find(m => m.userId === this.currentUserId());
    return me?.role === 'OWNER' || me?.role === 'ADMIN';
  });

  setTab(tab: DetailsTab): void {
    this.activeTab.set(tab);
  }

  onMemberSearch(event: Event): void {
    this.memberSearchQuery.set((event.target as HTMLInputElement).value);
  }

  onClose(): void {
    this.closed.emit();
  }

  onLeave(): void {
    this.leaveRequested.emit();
  }

  onDelete(): void {
    this.deleteRequested.emit();
  }

  onAddMember(): void {
    this.addMemberRequested.emit();
  }

  getRoleLabel(role: string): string {
    switch (role) {
      case 'OWNER':
        return 'Propietario';
      case 'ADMIN':
        return 'Admin';
      default:
        return 'Miembro';
    }
  }

  getStatusLabel(member: ChannelMemberDetail): string {
    if (member.isActive) return 'Activo';
    return 'Inactivo';
  }
}
