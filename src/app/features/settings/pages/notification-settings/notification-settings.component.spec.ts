import { Location } from '@angular/common';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { NotificationPreferencesService } from '../../services/notification-preferences.service';
import { NotificationSettingsComponent } from './notification-settings.component';

describe('NotificationSettingsComponent', () => {
  const preferences = {
    getPreference: jest.fn(),
    updatePreference: jest.fn(),
  };

  beforeEach(async () => {
    jest.clearAllMocks();
    preferences.getPreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true })
    );
    await TestBed.configureTestingModule({
      imports: [NotificationSettingsComponent],
      providers: [
        { provide: NotificationPreferencesService, useValue: preferences },
        {
          provide: WorkspaceStore,
          useValue: { selectedWorkspace: signal({ id: 'workspace-1', name: 'Acme' }) },
        },
        { provide: Location, useValue: { back: jest.fn() } },
      ],
    }).compileComponents();
  });

  it('loads the selected workspace preference', async () => {
    const fixture = TestBed.createComponent(NotificationSettingsComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const toggle = fixture.nativeElement.querySelector('[role="switch"]') as HTMLInputElement;
    expect(preferences.getPreference).toHaveBeenCalledWith('workspace-1');
    expect(toggle.checked).toBe(true);
    expect(toggle.disabled).toBe(false);
  });

  it('rolls back the toggle when the update fails', async () => {
    preferences.updatePreference.mockReturnValue(throwError(() => new Error('offline')));
    const fixture = TestBed.createComponent(NotificationSettingsComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const toggle = fixture.nativeElement.querySelector('[role="switch"]') as HTMLInputElement;
    toggle.click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(preferences.updatePreference).toHaveBeenCalledWith('workspace-1', {
      notifyOnReplies: false,
    });
    expect(toggle.checked).toBe(true);
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain(
      'No pudimos actualizar'
    );
  });
});
