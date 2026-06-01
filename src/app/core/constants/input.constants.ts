export const FORM_FIELD_NAMES = {
  EMAIL: 'email',
  PASSWORD: 'password',
  NEW_PASSWORD: 'newPassword',
  CONFIRM_PASSWORD: 'confirmPassword',
  USERNAME: 'username',
  NAME: 'name',
  REMEMBER_ME: 'rememberMe',
  CODE: 'code',
} as const;

export const VALIDATION_ERROR_KEYS = {
  REQUIRED: 'required',
  MIN_LENGTH: 'minlength',
  MAX_LENGTH: 'maxlength',
  EMAIL: 'email',
  PATTERN: 'pattern',
} as const;

export const KEYBOARD_KEYS = {
  BACKSPACE: 'Backspace',
  DELETE: 'Delete',
  ARROW_LEFT: 'ArrowLeft',
  ARROW_RIGHT: 'ArrowRight',
  TAB: 'Tab',
  ENTER: 'Enter',
} as const;

export const CODE_INPUT = {
  PREFIX: 'code-',
  DEFAULT_LENGTH: 6,
  AUTO_SUBMIT_DELAY_MS: 100,
} as const;

export const PASSWORD = {
  MIN_LENGTH: 8,
  MAX_LENGTH: 128,
} as const;
