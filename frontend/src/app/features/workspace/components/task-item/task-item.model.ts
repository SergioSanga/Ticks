export type TaskPriority = 'Alta' | 'Media' | 'Baja';

export interface Task {
  id: number;
  code: string;
  title: string;
  area: string;
  due: string;
  owner: string;
  priority: TaskPriority;
  completed: boolean;
}
