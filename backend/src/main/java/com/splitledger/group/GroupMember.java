package com.splitledger.group;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "group_members")
public class GroupMember {

    @EmbeddedId
    private GroupMemberId id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private GroupRole role;

    protected GroupMember() {
        // required by JPA
    }

    public GroupMember(Long groupId, Long userId, GroupRole role) {
        this.id = new GroupMemberId(groupId, userId);
        this.role = role;
    }

    public GroupMemberId getId() { return id; }
    public Long getGroupId() { return id.getGroupId(); }
    public Long getUserId() { return id.getUserId(); }
    public GroupRole getRole() { return role; }
}
