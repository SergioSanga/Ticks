import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { AuthService } from '../../features/auth/services/auth.service';

@Injectable({ providedIn: 'root' })
export class TokenRefreshService {
  private readonly authService = inject(AuthService);

  refresh(): Observable<string> {
    // AuthService owns deduplication and invalidation when the session changes.
    return this.authService.refreshToken().pipe(map(response => response.accessToken));
  }
}
