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
      title: 'Canales',
      description: 'Crea canales por equipo o tema y mantén las conversaciones organizadas.',
    },
    {
      icon: 'check-square',
      title: 'Tareas',
      description: 'Crea tareas, asígnalas a tu equipo y haz seguimiento de lo que queda por hacer.',
    },
    {
      icon: 'folder',
      title: 'Archivos',
      description: 'Comparte y encuentra fácilmente los archivos que necesitas para trabajar con tu equipo.',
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
