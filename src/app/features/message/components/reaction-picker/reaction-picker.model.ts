export interface ReactionSection {
  readonly label: string;
  readonly emojis: readonly string[];
}

export const REACTION_SECTIONS: readonly ReactionSection[] = [
  {
    label: 'Frecuentes',
    emojis: ['😀', '😂', '😍', '🥳', '😎', '🤔', '😢', '😡', '👍', '👏'],
  },
  {
    label: 'Gestos',
    emojis: ['🙏', '💪', '👌', '✨', '🔥', '❤️', '💜', '💚', '💙', '💛'],
  },
  {
    label: 'Símbolos',
    emojis: ['✅', '❌', '⚡', '🎉', '🚀', '👀', '🤝', '🙌', '🤩', '🥺'],
  },
] as const;
