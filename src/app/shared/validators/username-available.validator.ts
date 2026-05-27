import { AbstractControl, AsyncValidatorFn, ValidationErrors } from '@angular/forms';
import { Observable, of, timer } from 'rxjs';
import { map, switchMap, catchError } from 'rxjs/operators';
import { AuthService } from '../../features/auth/services/auth.service';

export function usernameAvailableValidator(authService: AuthService): AsyncValidatorFn {
  return (control: AbstractControl): Observable<ValidationErrors | null> => {
    const value = control.value;
    if (!value || typeof value !== 'string' || value.length < 2) {
      return of(null);
    }
    return timer(300).pipe(
      switchMap(() => authService.checkUsername(value)),
      map((response) => (response.available ? null : { usernameTaken: true })),
      catchError(() => of(null))
    );
  };
}
