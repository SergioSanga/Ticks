export type ToolbarTextStyle = 'bold' | 'italic' | 'strike' | 'code' | null;

export interface ToolbarCommand {
  id: string;
  label?: string;
  icon?: string;
  glyph?: string;
  style?: ToolbarTextStyle;
  wide?: boolean;
  active?: boolean;
}
