import { RouterReducerState } from '@ngrx/router-store';
import { AuthState } from './auth.state';

export interface AppState {
  router: RouterReducerState;
  auth: AuthState;
}
