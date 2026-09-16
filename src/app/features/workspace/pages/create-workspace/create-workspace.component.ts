import { Component, ChangeDetectionStrategy, inject, signal, computed } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ButtonComponent } from '../../../../shared/components/button';
import { WorkspaceService } from '../../services/workspace.service';
import { WorkspaceStore } from '../../store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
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
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);

  private readonly MIN_NAME_LENGTH = 2;

  readonly workspaceName = signal('');
  readonly isLoading = signal(false);
  readonly error = signal<string | null>(null);

  readonly isSubmitDisabled = computed(() => {
    return this.workspaceName().trim().length < this.MIN_NAME_LENGTH || this.isLoading();
  });

  onNameInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.workspaceName.set(value);
  }

  async onSubmit(event?: Event): Promise<void> {
    event?.preventDefault();
    if (this.isSubmitDisabled()) return;

    this.isLoading.set(true);
    this.error.set(null);

    try {
      const response = await firstValueFrom(
        this.workspaceService.createWorkspace({ name: this.workspaceName().trim() })
      );
      const inviteCode = response.inviteCode?.trim();
      this.workspaceStore.setSelectedWorkspace(response);
      if (inviteCode) {
        await this.router.navigate([
          `/${ROUTES.WORKSPACE.ROOT}`,
          ROUTES.WORKSPACE.JOIN,
          inviteCode,
        ]);
        return;
      }

      await this.router.navigate([`/${ROUTES.WORKSPACE.ROOT}`, ROUTES.WORKSPACE.JOIN]);
    } catch (err) {
      this.isLoading.set(false);
      this.error.set(this.mapError(err as HttpErrorResponse));
    }
  }

  onBack(): void {
    void this.router.navigate([`/${ROUTES.WELCOME}`]);
  }

  onLogout(): void {
    void this.authStore.logout();
  }

  private mapError(err: HttpErrorResponse): string {
    if (err.status === 409) return 'Ya existe un workspace con ese nombre';
    return err.error?.message ?? err.message ?? 'Error al crear el workspace';
  }
}
