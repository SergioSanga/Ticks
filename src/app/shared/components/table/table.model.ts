export type TableColumnAlign = 'left' | 'right';

export interface TableColumn {
  id: string;
  label: string;
  align?: TableColumnAlign;
}

export type TableActionVariant = 'edit' | 'warn' | 'ghost' | 'success' | 'primary';

export interface TableAction {
  id: string;
  label?: string;
  icon?: string;
  variant: TableActionVariant;
  iconOnly?: boolean;
  disabled?: boolean;
}

export type TableCellStatusIndicator = 'active' | 'away' | 'offline' | 'unread';
export type TableCellTagTone = 'public' | 'private';

export type TableCell =
  | { kind: 'text'; value: string; mono?: boolean; strong?: boolean; muted?: boolean }
  | { kind: 'channel'; name: string; icon?: string; joined?: boolean }
  | { kind: 'file'; ext: string; name: string }
  | { kind: 'status'; label: string; indicator: TableCellStatusIndicator }
  | { kind: 'members'; count: number }
  | { kind: 'tag'; label: string; tone: TableCellTagTone }
  | { kind: 'actions'; actions: TableAction[] };

export interface TableRow {
  id: string;
  cells: TableCell[];
  selected?: boolean;
  archived?: boolean;
}
