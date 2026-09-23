import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { EmojiItem, ReactionSection } from './reaction-picker.model';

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

  readonly visibleSections = computed<readonly ReactionSection[]>(() => {
    const query = this.#query().trim().toLowerCase();
    if (!query) return this.sections();
    return this.sections()
      .map(section => ({
        ...section,
        emojis: section.emojis.filter(emoji => this.matches(emoji, query)),
      }))
      .filter(section => section.emojis.length > 0);
  });

  readonly isEmpty = computed(() => this.visibleSections().length === 0);

  private matches(emoji: EmojiItem, query: string): boolean {
    return emoji.char === query || emoji.keywords.some(keyword => keyword.includes(query));
  }

  onSearch(value: string): void {
    this.#query.set(value);
  }

  onSearchKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      this.closed.emit();
      return;
    }
    if (event.key !== 'Enter') return;
    const first = this.visibleSections()[0]?.emojis[0];
    if (!first) return;
    event.preventDefault();
    this.picked.emit(first.char);
    this.closed.emit();
  }

  pick(emoji: string, event: Event): void {
    event.stopPropagation();
    this.picked.emit(emoji);
    this.closed.emit();
  }
}
