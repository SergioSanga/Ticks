import { fakeAsync, TestBed, tick } from '@angular/core/testing';
import { signal } from '@angular/core';
import { Subject } from 'rxjs';
import { TaskModalComponent } from './task-modal.component';
import { TasksService } from '../../services/tasks.service';
import { ChannelsService } from '../../../channels/services/channels.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { Channel } from '../../../channels/models/channel.model';

describe('TaskModalComponent channel context', () => {
  it('preserves the initial channel when async options arrive and allows explicitly clearing it', fakeAsync(() => {
    const channels = new Subject<Channel[]>();
    TestBed.configureTestingModule({
      providers: [
        { provide: TasksService, useValue: {} },
        { provide: ChannelsService, useValue: { loadWithMembership: () => channels } },
        { provide: WorkspaceStore, useValue: { selectedWorkspace: signal({ id: 'workspace-1' }) } },
      ],
    });
    const fixture = TestBed.createComponent(TaskModalComponent);
    fixture.componentRef.setInput('initialChannelId', 'channel-1');
    fixture.componentRef.setInput('open', true);
    fixture.detectChanges();
    tick();
    fixture.detectChanges();
    channels.next([{ id: 'channel-1', name: 'Planning' } as Channel]);
    tick();
    fixture.detectChanges();
    tick();
    const select: HTMLSelectElement = fixture.nativeElement.querySelector('#channel-select');
    expect(select.value).toBe('channel-1');
    select.value = '';
    select.dispatchEvent(new Event('change'));
    fixture.componentInstance.codeValue.set('SYN-1');
    fixture.componentInstance.titleValue.set('Task');
    const confirmed = jest.fn();
    fixture.componentInstance.confirmed.subscribe(confirmed);
    fixture.componentInstance.onConfirm();
    expect(confirmed).toHaveBeenCalledWith(expect.objectContaining({ channelId: null }));
  }));
});
