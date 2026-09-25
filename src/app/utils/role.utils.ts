import type { WorkspaceRole } from '../models/workspace.model';

export type { WorkspaceRole };

export const getRoleLabel = (role: WorkspaceRole | string | null | undefined): string => {
  switch (role?.toUpperCase()) {
    case 'OWNER':
      return 'Propietario';
    case 'ADMIN':
      return 'Administrador';
    case 'MEMBER':
      return 'Miembro';
    default:
      return 'Miembro';
  }
};

export const getWorkspaceRoleLabel = (
  role: WorkspaceRole | string | null | undefined,
  ownerId?: string | null,
  currentUserId?: string | null
): string => {
  if (role) return getRoleLabel(role);
  if (ownerId && currentUserId && ownerId === currentUserId) return 'Propietario';
  return 'Miembro';
};

export const getWorkspaceRoleKey = (
  role: WorkspaceRole | string | null | undefined,
  ownerId?: string | null,
  currentUserId?: string | null
): 'owner' | 'admin' | 'member' => {
  const label = getWorkspaceRoleLabel(role, ownerId, currentUserId);
  if (label === 'Propietario') return 'owner';
  if (label === 'Administrador') return 'admin';
  return 'member';
};
