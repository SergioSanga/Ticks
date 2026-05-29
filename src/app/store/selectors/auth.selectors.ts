import { createFeatureSelector, createSelector } from '@ngrx/store';
import { AUTH_FEATURE_KEY, AuthState } from '../state/auth.state';

export const selectAuthState = createFeatureSelector<AuthState>(AUTH_FEATURE_KEY);

export const selectUser = createSelector(selectAuthState, (state) => state.user);

export const selectIsAuthenticated = createSelector(selectAuthState, (state) => state.isAuthenticated);

export const selectAuthIsLoading = createSelector(selectAuthState, (state) => state.isLoading);

export const selectAuthError = createSelector(selectAuthState, (state) => state.error);

export const selectAuthChallengeToken = createSelector(selectAuthState, (state) => state.challengeToken);

export const selectUserName = createSelector(selectUser, (user) => user?.name ?? null);

export const selectUserEmail = createSelector(selectUser, (user) => user?.email ?? null);
