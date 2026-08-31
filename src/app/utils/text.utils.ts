export class TextUtils {
  static initialsOf(name: string): string {
    const initials = name
      .split(' ')
      .map(part => part.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
    return initials || 'U';
  }
}
