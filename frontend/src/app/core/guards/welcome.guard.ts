import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { FULL_ROUTES } from '../constants';
import { WorkspaceStore } from '../../features/workspace/store/workspace.store';

export const welcomeGuard: CanActivateFn = async () => {
  const workspaceStore = inject(WorkspaceStore);
  const router = inject(Router);
  await workspaceStore.loadWorkspaces();
  if (workspaceStore.hasWorkspaces()) {
    return router.createUrlTree([FULL_ROUTES.WORKSPACE_SELECT]);
  }
  return true;
};
