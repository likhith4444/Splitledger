package com.splitledger.group;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response shapes for the groups API. */
public final class GroupDtos {

    private GroupDtos() {
    }

    public record CreateGroupRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record AddMemberRequest(@NotBlank @Email String email) {
    }

    public record GroupSummary(Long id, String name, GroupRole myRole) {
    }

    public record MemberResponse(Long userId, String name, String email, GroupRole role) {
    }

    public record GroupDetail(Long id, String name, GroupRole myRole, List<MemberResponse> members) {
    }
}
