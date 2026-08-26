import { CommonModule } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { distinctUntilChanged, map } from 'rxjs';
import { ButtonComponent } from '@shared/components/button';
import { WorkspaceStore } from '../../store/workspace.store';

@Component({
  selector: 'app-join',
  standalone: true,
  imports: [CommonModule, ButtonComponent],
  templateUrl: './join.component.html',
  styleUrl: './join.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JoinComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  readonly store = inject(WorkspaceStore);

  readonly workspace = computed(() => this.store.workspace());
  readonly workspaceInitial = computed(() => this.store.workspaceInitial());
  readonly inviteUrl = computed(() => this.store.inviteUrl());
  readonly memberCountLabel = computed(() => this.store.memberCountLabel());
  readonly isLoading = computed(() => this.store.isLoading());
  readonly error = computed(() => this.store.error());
  readonly isJoining = computed(() => this.store.isJoining());
  readonly copyState = computed(() => this.store.copyState());
  readonly canContinue = computed(() => this.store.canContinue());

  ngOnInit(): void {
    this.route.paramMap
      .pipe(
        map(params => params.get('code')),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(code => void this.store.loadInvite(code));
  }

  retry(): void {
    void this.store.retry();
  }

  onCopyInviteLink(): void {
    void this.store.copyInviteLink();
  }

  onJoin(): void {
    void this.store.joinWorkspace();
  }

  onContinue(): void {
    void this.store.continueToChat();
  }
}
