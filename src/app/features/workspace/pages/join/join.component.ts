import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { distinctUntilChanged, map } from 'rxjs';
import { ButtonComponent } from '@shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';

@Component({
  selector: 'app-join',
  standalone: true,
  imports: [ButtonComponent],
  templateUrl: './join.component.html',
  styleUrl: './join.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JoinComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly authStore = inject(AuthStore);
  readonly store = inject(WorkspaceStore);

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

  onLogout(): void {
    void this.authStore.logout();
  }
}
