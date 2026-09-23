export interface EmojiItem {
  readonly char: string;
  readonly keywords: readonly string[];
}

export interface ReactionSection {
  readonly label: string;
  readonly emojis: readonly EmojiItem[];
}

const item = (char: string, ...keywords: string[]): EmojiItem => ({ char, keywords });

export const REACTION_SECTIONS: readonly ReactionSection[] = [
  {
    label: 'Frecuentes',
    emojis: [
      item('👍', 'like', 'pulgar', 'ok', 'bien', 'aprobado'),
      item('❤️', 'corazon', 'amor', 'rojo'),
      item('😂', 'risa', 'lol', 'jaja', 'gracioso'),
      item('🎉', 'fiesta', 'celebrar', 'party'),
      item('🔥', 'fuego', 'genial', 'fire'),
      item('👏', 'aplauso', 'bravo', 'clap'),
      item('✅', 'check', 'listo', 'hecho', 'ok'),
      item('🙏', 'gracias', 'porfavor', 'rezar'),
    ],
  },
  {
    label: 'Caras',
    emojis: [
      item('😀', 'sonrisa', 'feliz'),
      item('😅', 'nervioso', 'sudor', 'risa'),
      item('😊', 'contento', 'timido', 'feliz'),
      item('😍', 'enamorado', 'amor', 'ojos'),
      item('🥰', 'cariño', 'amor', 'feliz'),
      item('😘', 'beso', 'amor'),
      item('😎', 'genial', 'lentes', 'cool'),
      item('🤓', 'nerd', 'lentes', 'estudio'),
      item('🤔', 'pensar', 'duda', 'hmm'),
      item('😐', 'neutral', 'serio'),
      item('😴', 'dormir', 'sueño', 'cansado'),
      item('🤯', 'explotar', 'sorpresa', 'mente'),
      item('😭', 'llorar', 'triste'),
      item('😢', 'triste', 'lagrima'),
      item('😡', 'enojado', 'furia', 'rabia'),
      item('🥳', 'fiesta', 'cumpleaños', 'celebrar'),
      item('🤩', 'estrellas', 'wow', 'increible'),
      item('😬', 'incomodo', 'ups', 'tension'),
      item('🙃', 'ironia', 'alreves', 'sarcasmo'),
      item('🥹', 'emocion', 'ternura', 'aguantar'),
      item('😱', 'grito', 'susto', 'miedo'),
      item('🤒', 'enfermo', 'fiebre'),
      item('🥵', 'calor', 'sofocado'),
      item('🥶', 'frio', 'helado'),
    ],
  },
  {
    label: 'Gestos',
    emojis: [
      item('👎', 'dislike', 'mal', 'no'),
      item('👌', 'perfecto', 'ok', 'bien'),
      item('✌️', 'paz', 'victoria', 'dos'),
      item('🤝', 'acuerdo', 'trato', 'mano'),
      item('🙌', 'celebrar', 'manos', 'arriba'),
      item('💪', 'fuerza', 'musculo', 'animo'),
      item('👋', 'hola', 'saludo', 'chau'),
      item('🫡', 'saludo', 'militar', 'entendido'),
      item('✍️', 'escribir', 'nota', 'anotar'),
      item('🤞', 'suerte', 'dedos', 'cruzados'),
      item('👇', 'abajo', 'flecha', 'señalar'),
      item('👉', 'derecha', 'flecha', 'señalar'),
    ],
  },
  {
    label: 'Corazones',
    emojis: [
      item('🧡', 'corazon', 'naranja'),
      item('💛', 'corazon', 'amarillo'),
      item('💚', 'corazon', 'verde'),
      item('💙', 'corazon', 'azul'),
      item('💜', 'corazon', 'morado', 'violeta'),
      item('🖤', 'corazon', 'negro'),
      item('🤍', 'corazon', 'blanco'),
      item('💔', 'corazon', 'roto', 'triste'),
      item('💖', 'corazon', 'brillo', 'amor'),
      item('✨', 'brillo', 'estrellas', 'magia'),
      item('💫', 'mareo', 'estrella', 'brillo'),
      item('⭐', 'estrella', 'favorito'),
    ],
  },
  {
    label: 'Trabajo',
    emojis: [
      item('❌', 'error', 'no', 'cancelar', 'cruz'),
      item('⚠️', 'alerta', 'cuidado', 'warning'),
      item('❓', 'pregunta', 'duda', 'interrogacion'),
      item('❗', 'importante', 'atencion', 'exclamacion'),
      item('⚡', 'rapido', 'energia', 'rayo'),
      item('🚀', 'deploy', 'lanzar', 'rapido', 'cohete'),
      item('🐛', 'bug', 'error', 'insecto'),
      item('💡', 'idea', 'propuesta', 'luz'),
      item('📌', 'fijar', 'pin', 'importante'),
      item('📝', 'nota', 'escribir', 'documento'),
      item('👀', 'mirando', 'revisar', 'ojos'),
      item('🎯', 'objetivo', 'meta', 'blanco'),
      item('⏰', 'tiempo', 'alarma', 'reloj'),
      item('🔒', 'privado', 'bloqueado', 'candado'),
      item('📈', 'subir', 'grafico', 'crecer'),
      item('☕', 'cafe', 'descanso', 'pausa'),
    ],
  },
] as const;
