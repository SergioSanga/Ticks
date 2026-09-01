import { ChannelMember, ChannelMemberDetail } from '../models/channel.model';
import { WorkspaceMemberDto } from '../services/channels.service';
import { TextUtils, assignColor } from '../../../utils';

export function resolveChannelMembers(
  channelMembers: ChannelMember[],
  workspaceMembers: WorkspaceMemberDto[]
): ChannelMemberDetail[] {
  const membersMap = new Map(workspaceMembers.map(m => [m.userId, m]));
  return channelMembers.map(member => {
    const profile = membersMap.get(member.userId);
    const name = profile?.name ?? 'Unknown';
    return {
      userId: member.userId,
      name,
      username: profile?.username ?? '',
      role: member.role,
      joinedAt: member.joinedAt,
      isActive: profile?.isActive ?? false,
      initials: TextUtils.initialsOf(name),
      color: assignColor(member.userId),
    };
  });
}
