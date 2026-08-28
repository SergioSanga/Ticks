import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import { UpdateWorkspaceRequest, Workspace, WorkspaceInvite } from '../../../models';

export interface CreateWorkspaceRequest {
  name: string;
  icon?: string;
}

@Injectable({
  providedIn: 'root',
})
export class WorkspaceService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  private buildUrl(path: string): string {
    return `${this.baseUrl}${path}`;
  }

  createWorkspace(request: CreateWorkspaceRequest): Observable<Workspace> {
    return this.http.post<Workspace>(this.buildUrl(API_ENDPOINTS.WORKSPACES.CREATE), request);
  }

  getWorkspaces(): Observable<Workspace[]> {
    return this.http.get<Workspace[]>(this.buildUrl(API_ENDPOINTS.WORKSPACES.ROOT));
  }

  getWorkspaceById(id: string): Observable<Workspace> {
    return this.http.get<Workspace>(this.buildUrl(`${API_ENDPOINTS.WORKSPACES.BY_ID}/${id}`));
  }

  updateWorkspace(id: string, request: UpdateWorkspaceRequest): Observable<Workspace> {
    return this.http.patch<Workspace>(
      this.buildUrl(`${API_ENDPOINTS.WORKSPACES.BY_ID}/${id}`),
      request
    );
  }

  deleteWorkspace(id: string): Observable<void> {
    return this.http.delete<void>(this.buildUrl(`${API_ENDPOINTS.WORKSPACES.BY_ID}/${id}`));
  }

  getWorkspaceByInviteCode(code: string): Observable<WorkspaceInvite> {
    return this.http.get<WorkspaceInvite>(
      this.buildUrl(`${API_ENDPOINTS.WORKSPACES.INVITE}/${encodeURIComponent(code)}`)
    );
  }

  joinWorkspace(code: string): Observable<Workspace> {
    return this.http.post<Workspace>(
      this.buildUrl(`${API_ENDPOINTS.WORKSPACES.JOIN}/${encodeURIComponent(code)}`),
      null
    );
  }
}
