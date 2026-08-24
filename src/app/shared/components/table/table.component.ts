import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TableColumn, TableCell, TableRow } from './table.model';

@Component({
  selector: 'app-table',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './table.component.html',
  styleUrl: './table.component.scss',
})
export class TableComponent {
  readonly columns = input.required<TableColumn[]>();
  readonly rows = input.required<TableRow[]>();
  readonly rowSelected = output<string>();
  readonly actionTriggered = output<{ row: string; action: string }>();

  columnClasses(column: TableColumn): string {
    return column.align === 'right'
      ? 'syn-table__header-cell syn-table__header-cell--right'
      : 'syn-table__header-cell';
  }

  rowClasses(row: TableRow): string {
    const classes = ['syn-table__row'];
    if (row.selected) {
      classes.push('syn-table__row--selected');
    }
    if (row.archived) {
      classes.push('syn-table__row--archived');
    }
    return classes.join(' ');
  }

  cellClasses(cell: TableCell): string {
    if (cell.kind === 'text') {
      return cell.muted ? 'syn-table__cell syn-table__cell--muted' : 'syn-table__cell';
    }
    return 'syn-table__cell';
  }

  onAction(rowId: string, actionId: string): void {
    this.actionTriggered.emit({ row: rowId, action: actionId });
  }
}
