import { Component, computed, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-notification-pagination',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './notification-pagination.component.html',
  styleUrl: './notification-pagination.component.scss',
})
export class NotificationPaginationComponent {
  readonly currentPage = input(0);
  readonly totalPages = input(0);
  readonly totalElements = input(0);
  readonly pageSize = input(20);
  readonly pageChange = output<number>();

  protected readonly pageNumbers = computed(() => {
    const total = this.totalPages();
    const current = Math.min(this.currentPage(), total - 1);
    const start = Math.max(0, Math.min(current - 2, total - 5));
    const end = Math.min(total, start + 4);
    const range: number[] = [];
    for (let i = start; i < end; i++) range.push(i);
    return range;
  });

  protected readonly shownFrom = computed(() =>
    this.totalElements() === 0 ? 0 : this.currentPage() * this.pageSize() + 1
  );

  protected readonly shownTo = computed(() =>
    Math.min((this.currentPage() + 1) * this.pageSize(), this.totalElements())
  );

  protected previousPage(): void {
    this.pageChange.emit(this.currentPage() - 1);
  }

  protected goToPage(page: number): void {
    this.pageChange.emit(page);
  }

  protected nextPage(): void {
    this.pageChange.emit(this.currentPage() + 1);
  }
}
