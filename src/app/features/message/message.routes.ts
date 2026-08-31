import { Routes } from '@angular/router';

export const MESSAGE_ROUTES: Routes = [
  {
    path: '',
    loadComponent: () => import('./pages/chat/chat.component').then(m => m.ChatComponent),
  },
];
