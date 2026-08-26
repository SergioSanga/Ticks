import {
  Component,
  ChangeDetectionStrategy,
  DestroyRef,
  inject,
  signal,
  computed,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ButtonComponent } from '../../../../shared/components/button';
import { WorkspaceService } from '../../services/workspace.service';
import { ROUTES } from '../../../../core/constants';

@Component({
  selector: 'app-create-workspace',
  standalone: true,
  imports: [ButtonComponent],
  templateUrl: './create-workspace.component.html',
  styleUrl: './create-workspace.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CreateWorkspaceComponent {
  private readonly router = inject(Router);
  private readonly workspaceService = inject(WorkspaceService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly MIN_NAME_LENGTH = 2;

  readonly workspaceName = signal('');
  readonly isLoading = signal(false);
  readonly error = signal<string | null>(null);

  readonly initial = computed(() => {
    const name = this.workspaceName();
    return name.length > 0 ? name.charAt(0).toUpperCase() : 'W';
  });

  readonly isSubmitDisabled = computed(() => {
    return this.workspaceName().trim().length < this.MIN_NAME_LENGTH || this.isLoading();
  });

  onNameInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.workspaceName.set(value);
  }

  onSubmit(event?: Event): void {
    event?.preventDefault();
    if (this.isSubmitDisabled()) return;

    this.isLoading.set(true);
    this.error.set(null);

    this.workspaceService
      .createWorkspace({ name: this.workspaceName().trim() })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: response => {
          const inviteCode = response.inviteCode?.trim();
          if (inviteCode) {
            void this.router.navigate([
              `/${ROUTES.WORKSPACE.ROOT}`,
              ROUTES.WORKSPACE.JOIN,
              inviteCode,
            ]);
            return;
          }

          void this.router.navigate([`/${ROUTES.WORKSPACE.ROOT}`, ROUTES.WORKSPACE.JOIN]);
        },
        error: (err: HttpErrorResponse) => {
          this.isLoading.set(false);
          this.error.set(err.message || 'Error al crear el workspace');
        },
      });
  }

  onBack(): void {
    void this.router.navigate([`/${ROUTES.WELCOME}`]);
  }
}
