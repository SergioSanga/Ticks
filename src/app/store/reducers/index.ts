import { ActionReducerMap, MetaReducer } from '@ngrx/store';
import { routerReducer } from '@ngrx/router-store';
import { AppState } from '../state/app.state';
import { environment } from '../../../environments/environment';
import { authReducer } from './auth.reducer';

export const reducers: ActionReducerMap<AppState> = {
  router: routerReducer,
  auth: authReducer,
};

export const metaReducers: MetaReducer<AppState>[] = !environment.production ? [] : [];
