import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export type TaskScope = 'ALL' | 'PARTICIPATING';

export interface TaskAssigneeDto {
  readonly id: string;
  readonly userId: string;
  readonly username?: string;
  readonly name?: string;
}

export interface TaskDto {
  readonly id: string;
  readonly code: string;
  readonly workspaceId: string;
  readonly title: string;
  readonly description?: string;
  readonly status: 'TODO' | 'IN_PROGRESS' | 'DONE';
  readonly priority: 'LOW' | 'MEDIUM' | 'HIGH';
  readonly dueDate?: string;
  readonly completedAt?: string;
  readonly createdBy: string;
  readonly createdByUsername?: string;
  readonly createdByName?: string;
  readonly channelId?: string | null;
  readonly messageId?: string | null;
  readonly assignees: readonly TaskAssigneeDto[];
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface CreateTaskDto {
  readonly code: string;
  readonly title: string;
  readonly description?: string;
  readonly priority?: 'LOW' | 'MEDIUM' | 'HIGH';
  readonly dueDate?: string;
  readonly channelId?: string | null;
  readonly messageId?: string | null;
  readonly assigneeIds?: string[];
}

export type UpdateTaskDto = Partial<CreateTaskDto> & {
  readonly status?: 'TODO' | 'IN_PROGRESS' | 'DONE';
};

export interface WorkspaceMemberDto {
  readonly id: string;
  readonly userId: string;
  readonly username: string;
  readonly name: string;
  readonly roleName: string;
  readonly createdAt: string;
  readonly isActive: boolean;
}

@Injectable({ providedIn: 'root' })
export class TasksService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  private buildUrl(workspaceId: string, suffix = ''): string {
    return `${this.baseUrl}/workspaces/${workspaceId}/tasks${suffix}`;
  }

  private buildHeaders(workspaceId: string): HttpHeaders {
    return new HttpHeaders({ 'X-Workspace-Id': workspaceId });
  }

  getTasks(
    workspaceId: string,
    scope: TaskScope = 'ALL',
    channelId: string | null = null
  ): Observable<TaskDto[]> {
    let params = new HttpParams().set('scope', scope);
    if (channelId) params = params.set('channelId', channelId);
    return this.http.get<TaskDto[]>(this.buildUrl(workspaceId), {
      headers: this.buildHeaders(workspaceId),
      params,
    });
  }

  getTask(workspaceId: string, taskId: string): Observable<TaskDto> {
    return this.http.get<TaskDto>(this.buildUrl(workspaceId, `/${taskId}`), {
      headers: this.buildHeaders(workspaceId),
    });
  }

  createTask(workspaceId: string, dto: CreateTaskDto): Observable<TaskDto> {
    return this.http.post<TaskDto>(this.buildUrl(workspaceId), dto, {
      headers: this.buildHeaders(workspaceId),
    });
  }

  updateTask(workspaceId: string, taskId: string, dto: UpdateTaskDto): Observable<TaskDto> {
    return this.http.patch<TaskDto>(this.buildUrl(workspaceId, `/${taskId}`), dto, {
      headers: this.buildHeaders(workspaceId),
    });
  }

  deleteTask(workspaceId: string, taskId: string): Observable<void> {
    return this.http.delete<void>(this.buildUrl(workspaceId, `/${taskId}`), {
      headers: this.buildHeaders(workspaceId),
    });
  }

  searchMembers(workspaceId: string, query: string, limit = 10): Observable<WorkspaceMemberDto[]> {
    const params = new HttpParams().set('query', query).set('limit', String(limit));
    return this.http.get<WorkspaceMemberDto[]>(
      `${this.baseUrl}/workspaces/${workspaceId}/members/search`,
      { headers: this.buildHeaders(workspaceId), params }
    );
  }
}
