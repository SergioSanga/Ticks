import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ToolbarCommand } from './toolbar.model';

@Component({
  selector: 'app-toolbar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './toolbar.component.html',
  styleUrl: './toolbar.component.scss',
})
export class ToolbarComponent {
  readonly commands = input.required<(ToolbarCommand | '|')[]>();
  readonly commandTriggered = output<string>();

  btnClasses(command: ToolbarCommand): string {
    const classes = ['syn-toolbar__btn'];
    if (command.style) {
      classes.push(`syn-toolbar__btn--${command.style}`);
    }
    if (command.wide) {
      classes.push('syn-toolbar__btn--wide');
    }
    if (command.active) {
      classes.push('syn-toolbar__btn--active');
    }
    return classes.join(' ');
  }

  isDivider(item: ToolbarCommand | '|'): boolean {
    return item === '|';
  }

  asCommand(item: ToolbarCommand | '|'): ToolbarCommand | null {
    return item === '|' ? null : item;
  }
}
