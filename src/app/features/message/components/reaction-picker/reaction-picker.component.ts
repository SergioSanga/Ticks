import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { ReactionSection } from './reaction-picker.model';

@Component({
  selector: 'app-reaction-picker',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './reaction-picker.component.html',
  styleUrl: './reaction-picker.component.scss',
})
export class ReactionPickerComponent {
  readonly sections = input.required<ReactionSection[]>();
  readonly picked = output<string>();

  readonly #query = signal('');

  readonly query = computed(() => this.#query());

  readonly searching = computed(() => this.#query().trim().length > 0);

  readonly visibleSections = computed(() => {
    const query = this.#query().trim().toLowerCase();
    if (!query) {
      return this.sections().map(section => ({ ...section, visible: false }));
    }
    return this.sections().map(section => ({
      ...section,
      visible: section.label.toLowerCase().includes(query),
    }));
  });

  onSearch(value: string): void {
    this.#query.set(value);
  }

  pick(emoji: string): void {
    this.picked.emit(emoji);
  }
}
