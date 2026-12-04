export type TaskStatus = 'todo' | 'in_progress' | 'done';
export type TaskPriority = 'low' | 'medium' | 'high';
export type TaskFilter = 'my' | 'all' | 'todo' | 'in_progress' | 'done';

export interface TaskAssignee {
  readonly id: string;
  readonly name: string;
  readonly initials: string;
}

export interface Task {
  readonly id: string;
  readonly code: string;
  readonly title: string;
  readonly status: TaskStatus;
  readonly priority: TaskPriority;
  readonly dueDate: string;
  readonly assignees: readonly TaskAssignee[];
  readonly workspaceId?: string;
  readonly description?: string;
  readonly createdBy?: string;
  readonly createdByName?: string;
  readonly channelId?: string | null;
  readonly messageId?: string | null;
  readonly createdAt?: string;
  readonly updatedAt?: string;
}
