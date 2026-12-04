import { AvatarColor } from '../features/workspace/models/chat-view.model';

const AVATAR_COLORS: readonly AvatarColor[] = [
  AvatarColor.Blurple,
  AvatarColor.Green,
  AvatarColor.Amber,
  AvatarColor.Red,
];

export const assignColor = (userId: string): AvatarColor => {
  let hash = 0;
  for (let i = 0; i < userId.length; i++) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return AVATAR_COLORS[Math.abs(hash) % AVATAR_COLORS.length];
};
