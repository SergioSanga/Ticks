import { ChangeDetectionStrategy, Component, ElementRef, model, viewChild } from '@angular/core';

@Component({
  selector: 'app-responsive-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './responsive-sidebar.component.html',
  styleUrl: './responsive-sidebar.component.scss',
  host: { '(document:keydown.escape)': 'close()' },
})
export class ResponsiveSidebarComponent {
  readonly open = model(false);
  private readonly toggle = viewChild<ElementRef<HTMLButtonElement>>('toggle');

  close(): void {
    if (!this.open()) return;
    this.open.set(false);
    this.toggle()?.nativeElement.focus();
  }
}
