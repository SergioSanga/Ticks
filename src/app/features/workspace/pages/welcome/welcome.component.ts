import { Component, ChangeDetectionStrategy, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';

@Component({
  selector: 'app-welcome',
  standalone: true,
  imports: [ButtonComponent],
  templateUrl: './welcome.component.html',
  styleUrl: './welcome.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WelcomeComponent {
  private readonly router = inject(Router);
  private readonly authStore = inject(AuthStore);

  readonly features = [
    {
      icon: 'hash',
      title: 'Canales organizados',
      description: 'Conversaciones por tema, proyecto o equipo.',
    },
    {
      icon: 'check-square',
      title: 'Tareas compartidas',
      description: 'Asigne, siga y complete tareas en equipo.',
    },
    {
      icon: 'folder',
      title: 'Archivos centralizados',
      description: 'Todos los archivos del equipo en un solo lugar.',
    },
  ];

  onCreateWorkspace(): void {
    void this.router.navigate(['/workspace', 'create']);
  }

  onJoinWorkspace(): void {
    void this.router.navigate(['/workspace', 'select']);
  }

  onLogout(): void {
    void this.authStore.logout();
  }
}
