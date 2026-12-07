package com.splitledger.group;

import com.splitledger.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Central place for group authorization (RBAC).
 * Non-members get 404, not 403, so outsiders can't discover which group ids exist.
 */
@Service
public class GroupAccessService {

    private final GroupMemberRepository members;

    public GroupAccessService(GroupMemberRepository members) {
        this.members = members;
    }

    public GroupMember requireMember(Long groupId, Long userId) {
        return members.findById(new GroupMemberId(groupId, userId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    public GroupMember requireOwner(Long groupId, Long userId) {
        GroupMember member = requireMember(groupId, userId);
        if (member.getRole() != GroupRole.OWNER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the group owner can do this");
        }
        return member;
    }
}
