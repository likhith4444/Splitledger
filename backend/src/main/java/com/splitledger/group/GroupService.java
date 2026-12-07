package com.splitledger.group;

import com.splitledger.common.ApiException;
import com.splitledger.group.GroupDtos.GroupDetail;
import com.splitledger.group.GroupDtos.GroupSummary;
import com.splitledger.group.GroupDtos.MemberResponse;
import com.splitledger.user.User;
import com.splitledger.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GroupService {

    private final ExpenseGroupRepository groups;
    private final GroupMemberRepository members;
    private final UserRepository users;
    private final GroupAccessService access;

    public GroupService(ExpenseGroupRepository groups, GroupMemberRepository members,
                        UserRepository users, GroupAccessService access) {
        this.groups = groups;
        this.members = members;
        this.users = users;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<GroupSummary> listMyGroups(Long userId) {
        Map<Long, GroupRole> myRoles = members.findByIdUserId(userId).stream()
                .collect(Collectors.toMap(GroupMember::getGroupId, GroupMember::getRole));
        return groups.findAllForUser(userId).stream()
                .map(g -> new GroupSummary(g.getId(), g.getName(), myRoles.get(g.getId())))
                .toList();
    }

    /** Creates the group and makes the creator its OWNER in one transaction. */
    @Transactional
    public GroupDetail createGroup(Long userId, String name) {
        ExpenseGroup group = groups.save(new ExpenseGroup(name.trim(), userId));
        members.save(new GroupMember(group.getId(), userId, GroupRole.OWNER));
        return buildDetail(group, userId);
    }

    @Transactional(readOnly = true)
    public GroupDetail getGroup(Long groupId, Long userId) {
        access.requireMember(groupId, userId);
        return buildDetail(loadGroup(groupId), userId);
    }

    @Transactional
    public GroupDetail addMember(Long groupId, Long ownerId, String email) {
        access.requireOwner(groupId, ownerId);
        User newMember = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No SplitLedger account uses that email"));
        if (members.existsById(new GroupMemberId(groupId, newMember.getId()))) {
            throw new ApiException(HttpStatus.CONFLICT, "That person is already in this group");
        }
        members.save(new GroupMember(groupId, newMember.getId(), GroupRole.MEMBER));
        return buildDetail(loadGroup(groupId), ownerId);
    }

    private ExpenseGroup loadGroup(Long groupId) {
        return groups.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group not found"));
    }

    private GroupDetail buildDetail(ExpenseGroup group, Long viewerId) {
        List<GroupMember> groupMembers = members.findByIdGroupId(group.getId());
        Map<Long, User> usersById = users.findAllById(
                        groupMembers.stream().map(GroupMember::getUserId).toList()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<MemberResponse> memberResponses = groupMembers.stream()
                .map(m -> {
                    User u = usersById.get(m.getUserId());
                    return new MemberResponse(u.getId(), u.getName(), u.getEmail(), m.getRole());
                })
                .sorted(Comparator.comparing((MemberResponse m) -> m.role() != GroupRole.OWNER)
                        .thenComparing(MemberResponse::name))
                .toList();

        GroupRole myRole = groupMembers.stream()
                .filter(m -> m.getUserId().equals(viewerId))
                .map(GroupMember::getRole)
                .findFirst()
                .orElse(null);

        return new GroupDetail(group.getId(), group.getName(), myRole, memberResponses);
    }
}
