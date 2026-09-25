import { Location } from '@angular/common';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { NotificationSoundService } from '../../../notifications/services/notification-sound.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { NotificationPreferencesService } from '../../services/notification-preferences.service';
import { NotificationSettingsComponent } from './notification-settings.component';

describe('NotificationSettingsComponent', () => {
  const preferences = {
    getPreference: jest.fn(),
    updatePreference: jest.fn(),
  };
  const sound = {
    setEnabled: jest.fn(),
    play: jest.fn(),
  };

  beforeEach(async () => {
    jest.clearAllMocks();
    preferences.getPreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: true })
    );
    await TestBed.configureTestingModule({
      imports: [NotificationSettingsComponent],
      providers: [
        { provide: NotificationPreferencesService, useValue: preferences },
        { provide: NotificationSoundService, useValue: sound },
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

  it('toggles the notification sound preference', async () => {
    preferences.updatePreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: false })
    );
    const fixture = TestBed.createComponent(NotificationSettingsComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const toggles = fixture.nativeElement.querySelectorAll(
      '[role="switch"]'
    ) as NodeListOf<HTMLInputElement>;
    toggles[1].click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(preferences.updatePreference).toHaveBeenCalledWith('workspace-1', {
      soundEnabled: false,
    });
    expect(sound.setEnabled).toHaveBeenCalledWith(false);
    expect(toggles[1].checked).toBe(false);
  });

  it('previews the sound when the toggle is switched on', async () => {
    preferences.getPreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: false })
    );
    preferences.updatePreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: true })
    );
    const fixture = TestBed.createComponent(NotificationSettingsComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const toggles = fixture.nativeElement.querySelectorAll(
      '[role="switch"]'
    ) as NodeListOf<HTMLInputElement>;
    toggles[1].click();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(sound.setEnabled).toHaveBeenCalledWith(true);
    expect(sound.play).toHaveBeenCalledTimes(1);
    expect(toggles[1].checked).toBe(true);
  });
});
