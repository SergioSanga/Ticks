import { Routes } from '@angular/router';
import { ROUTES } from '../../core/constants';

export const CHANNELS_ROUTES: Routes = [
  {
    path: '',
    redirectTo: ROUTES.CHANNELS.MANAGEMENT,
    pathMatch: 'full',
  },
  {
    path: ROUTES.CHANNELS.MANAGEMENT,
    loadComponent: () =>
      import('./pages/channels-management/channels-management.component').then(
        m => m.ChannelsManagementComponent
      ),
  },
];
