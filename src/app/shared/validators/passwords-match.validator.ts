import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const PASSWORDS_MISMATCH = 'passwordsMismatch';

export function passwordsMatchValidator(
  passwordControlName: string,
  confirmationControlName: string
): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const password = group.get(passwordControlName)?.value;
    const confirmation = group.get(confirmationControlName)?.value;

    if (!confirmation) {
      return null;
    }

    return password === confirmation ? null : { [PASSWORDS_MISMATCH]: true };
  };
}
