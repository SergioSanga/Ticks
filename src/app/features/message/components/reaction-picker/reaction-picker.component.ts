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
  readonly sections = input.required<readonly ReactionSection[]>();
  readonly picked = output<string>();
  readonly closed = output<void>();

  readonly #query = signal('');

  readonly query = computed(() => this.#query());

  readonly searching = computed(() => this.#query().trim().length > 0);

  readonly visibleSections = computed(() => {
    const query = this.#query().trim();
    if (!query) {
      return this.sections().map(section => ({
        ...section,
        emojis: [...section.emojis],
        visible: true,
      }));
    }
    const lower = query.toLowerCase();
    return this.sections()
      .map(section => {
        const filtered = section.emojis.filter(
          emoji => emoji.includes(query) || emoji.toLowerCase().includes(lower)
        );
        return {
          ...section,
          emojis: filtered,
          visible: filtered.length > 0,
        };
      })
      .filter(section => section.visible);
  });

  onSearch(value: string): void {
    this.#query.set(value);
  }

  pick(emoji: string, event: Event): void {
    event.stopPropagation();
    this.picked.emit(emoji);
    this.closed.emit();
  }
}
