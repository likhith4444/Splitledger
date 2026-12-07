package com.splitledger.expense;

import com.splitledger.group.GroupMember;
import com.splitledger.group.GroupMemberRepository;
import com.splitledger.user.User;
import com.splitledger.user.UserRepository;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Looks up the members of a group with their display names, ordered by user id. */
@Component
public class GroupDirectory {

    private final GroupMemberRepository members;
    private final UserRepository users;

    public GroupDirectory(GroupMemberRepository members, UserRepository users) {
        this.members = members;
        this.users = users;
    }

    public Map<Long, String> memberNames(Long groupId) {
        List<Long> ids = members.findByIdGroupId(groupId).stream()
                .map(GroupMember::getUserId)
                .sorted()
                .toList();
        Map<Long, String> namesById = new LinkedHashMap<>();
        Map<Long, String> loaded = new LinkedHashMap<>();
        for (User u : users.findAllById(ids)) {
            loaded.put(u.getId(), u.getName());
        }
        for (Long id : ids) {
            namesById.put(id, loaded.get(id));
        }
        return namesById;
    }
}
