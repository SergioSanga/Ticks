import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { NotificationPreferencesService } from '../../settings/services/notification-preferences.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { NotificationSoundService } from './notification-sound.service';

type AudioContextMock = {
  state: string;
  currentTime: number;
  destination: Record<string, unknown>;
  createGain: jest.Mock;
  createOscillator: jest.Mock;
  resume: jest.Mock;
  close: jest.Mock;
};

const createAudioContextMock = (state = 'running') => {
  const gain = {
    connect: jest.fn(),
    gain: {
      setValueAtTime: jest.fn(),
      exponentialRampToValueAtTime: jest.fn(),
    },
  };
  const oscillator = {
    type: 'sine',
    frequency: { setValueAtTime: jest.fn() },
    connect: jest.fn(),
    start: jest.fn(),
    stop: jest.fn(),
  };
  const context: AudioContextMock = {
    state,
    currentTime: 0,
    destination: {},
    createGain: jest.fn(() => gain),
    createOscillator: jest.fn(() => oscillator),
    resume: jest.fn(() => {
      context.state = 'running';
      return Promise.resolve();
    }),
    close: jest.fn(() => Promise.resolve()),
  };
  return { context, oscillator };
};

describe('NotificationSoundService', () => {
  const preferences = {
    getPreference: jest.fn(),
  };

  beforeEach(() => {
    jest.clearAllMocks();
    preferences.getPreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: true })
    );
    TestBed.configureTestingModule({
      providers: [
        { provide: NotificationPreferencesService, useValue: preferences },
        {
          provide: WorkspaceStore,
          useValue: { selectedWorkspace: signal({ id: 'workspace-1' }) },
        },
      ],
    });
  });

  afterEach(() => {
    Reflect.deleteProperty(window, 'AudioContext');
  });

  it('loads the sound preference for the selected workspace', fakeAsync(() => {
    preferences.getPreference.mockReturnValue(
      of({ workspaceId: 'workspace-1', notifyOnReplies: true, soundEnabled: false })
    );

    const service = TestBed.inject(NotificationSoundService);
    tick();

    expect(preferences.getPreference).toHaveBeenCalledWith('workspace-1');
    expect(service.enabled()).toBe(false);
  }));

  it('defaults to enabled when the preference request fails', fakeAsync(() => {
    preferences.getPreference.mockReturnValue(throwError(() => new Error('offline')));

    const service = TestBed.inject(NotificationSoundService);
    tick();

    expect(service.enabled()).toBe(true);
  }));

  it('plays a chime when sound is enabled', () => {
    const { context, oscillator } = createAudioContextMock();
    Reflect.set(
      window,
      'AudioContext',
      jest.fn(() => context)
    );
    const service = TestBed.inject(NotificationSoundService);

    service.play();

    expect(context.createOscillator).toHaveBeenCalledTimes(2);
    expect(oscillator.start).toHaveBeenCalledTimes(2);
    expect(oscillator.stop).toHaveBeenCalledTimes(2);
  });

  it('does not play when sound is disabled', () => {
    const { context } = createAudioContextMock();
    Reflect.set(
      window,
      'AudioContext',
      jest.fn(() => context)
    );
    const service = TestBed.inject(NotificationSoundService);

    service.setEnabled(false);
    service.play();

    expect(context.createOscillator).not.toHaveBeenCalled();
  });

  it('fails silently when the browser has no AudioContext', () => {
    const service = TestBed.inject(NotificationSoundService);

    expect(() => service.play()).not.toThrow();
  });

  it('creates and resumes the audio context on the first user gesture', () => {
    const { context } = createAudioContextMock('suspended');
    const ctor = jest.fn(() => context);
    Reflect.set(window, 'AudioContext', ctor);

    TestBed.inject(NotificationSoundService);
    expect(ctor).not.toHaveBeenCalled();

    window.dispatchEvent(new Event('pointerdown'));

    expect(ctor).toHaveBeenCalledTimes(1);
    expect(context.resume).toHaveBeenCalledTimes(1);
    expect(context.state).toBe('running');
  });

  it('defers the chime until a suspended context resumes', async () => {
    const { context, oscillator } = createAudioContextMock('suspended');
    Reflect.set(
      window,
      'AudioContext',
      jest.fn(() => context)
    );
    const service = TestBed.inject(NotificationSoundService);

    service.play();
    expect(context.createOscillator).not.toHaveBeenCalled();

    await Promise.resolve();

    expect(context.createOscillator).toHaveBeenCalledTimes(2);
    expect(oscillator.start).toHaveBeenCalledTimes(2);
  });
});
