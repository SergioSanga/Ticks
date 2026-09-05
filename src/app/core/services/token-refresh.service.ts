import { Injectable, inject } from '@angular/core';
import { Observable, finalize, map, shareReplay, throwError } from 'rxjs';
import { AuthService } from '../../features/auth/services/auth.service';

@Injectable({ providedIn: 'root' })
export class TokenRefreshService {
  private readonly authService = inject(AuthService);
  private inFlight: Observable<string> | null = null;

  refresh(): Observable<string> {
    if (!this.authService.getRefreshToken()) {
      return throwError(() => new Error('No refresh token available'));
    }

    this.inFlight ??= this.authService.refreshToken().pipe(
      map(response => response.accessToken),
      finalize(() => (this.inFlight = null)),
      shareReplay({ bufferSize: 1, refCount: false })
    );

    return this.inFlight;
  }
}
