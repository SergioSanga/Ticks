import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import { Workspace, WorkspaceInvite } from '../../../models';

export interface CreateWorkspaceRequest {
  name: string;
  icon?: string;
}

@Injectable({
  providedIn: 'root',
})
export class WorkspaceService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = environment.apiUrl;

  createWorkspace(request: CreateWorkspaceRequest): Observable<Workspace> {
    return this.http.post<Workspace>(`${this.apiUrl}${API_ENDPOINTS.WORKSPACES.CREATE}`, request);
  }

  getWorkspaces(): Observable<Workspace[]> {
    return this.http.get<Workspace[]>(`${this.apiUrl}${API_ENDPOINTS.WORKSPACES.ROOT}`);
  }

  getWorkspaceByInviteCode(code: string): Observable<WorkspaceInvite> {
    return this.http.get<WorkspaceInvite>(
      `${this.apiUrl}${API_ENDPOINTS.WORKSPACES.INVITE}/${encodeURIComponent(code)}`
    );
  }

  joinWorkspace(code: string): Observable<Workspace> {
    return this.http.post<Workspace>(
      `${this.apiUrl}${API_ENDPOINTS.WORKSPACES.JOIN}/${encodeURIComponent(code)}`,
      null
    );
  }
}
