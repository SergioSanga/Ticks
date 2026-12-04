import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-ai-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg class="ai-icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <path d="M11 2l1.8 4.9L17.7 8.7l-4.9 1.8L11 15.4 9.2 10.5 4.3 8.7l4.9-1.8L11 2z" />
      <path d="M18.5 14l.9 2.4 2.4.9-2.4.9-.9 2.4-.9-2.4-2.4-.9 2.4-.9.9-2.4z" />
    </svg>
  `,
  styles: [
    `
      :host {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        line-height: 0;
        vertical-align: middle;
      }
      .ai-icon {
        width: 1em;
        height: 1em;
        fill: currentColor;
      }
    `,
  ],
})
export class AiIconComponent {}
