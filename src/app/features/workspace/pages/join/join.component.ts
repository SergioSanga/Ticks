import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { distinctUntilChanged, map } from 'rxjs';
import { ButtonComponent } from '@shared/components/button';
import { ToastComponent } from '@shared/components/toast';
import { AuthStore } from '../../../auth/store/auth.store';
import { WorkspaceStore } from '../../store/workspace.store';

const TOAST_DURATION_MS = 2000;

@Component({
  selector: 'app-join',
  standalone: true,
  imports: [ButtonComponent, ToastComponent],
  templateUrl: './join.component.html',
  styleUrl: './join.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class JoinComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly authStore = inject(AuthStore);
  private toastTimer: ReturnType<typeof setTimeout> | null = null;
  readonly store = inject(WorkspaceStore);
  readonly toastVisible = signal(false);
  readonly toastMessage = signal('');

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

  async onJoin(): Promise<void> {
    const joined = await this.store.joinWorkspace();
    if (!joined) return;
    this.showToast(
      this.store.isAlreadyMember()
        ? 'Ya eres miembro de este workspace'
        : 'Te has unido al workspace'
    );
  }

  onContinue(): void {
    void this.store.continueToChat();
  }

  onLogout(): void {
    void this.authStore.logout();
  }

  private showToast(message: string): void {
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastMessage.set(message);
    this.toastVisible.set(true);
    this.toastTimer = setTimeout(() => this.toastVisible.set(false), TOAST_DURATION_MS);
  }
}
