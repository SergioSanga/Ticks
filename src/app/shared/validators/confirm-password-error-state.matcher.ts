import { FormControl, FormGroupDirective, NgForm } from '@angular/forms';
import { ErrorStateMatcher } from '@angular/material/core';
import { PASSWORDS_MISMATCH } from './passwords-match.validator';

export class ConfirmPasswordErrorStateMatcher implements ErrorStateMatcher {
  isErrorState(control: FormControl | null, _form: FormGroupDirective | NgForm | null): boolean {
    if (!control) {
      return false;
    }

    const hasMismatch = control.parent?.hasError(PASSWORDS_MISMATCH) ?? false;
    const isInvalid = control.invalid || hasMismatch;

    return isInvalid && (control.dirty || control.touched);
  }
}
