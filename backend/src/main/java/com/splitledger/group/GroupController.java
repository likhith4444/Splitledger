package com.splitledger.group;

import com.splitledger.common.CurrentUser;
import com.splitledger.group.GroupDtos.AddMemberRequest;
import com.splitledger.group.GroupDtos.CreateGroupRequest;
import com.splitledger.group.GroupDtos.GroupDetail;
import com.splitledger.group.GroupDtos.GroupSummary;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<GroupSummary> myGroups(@AuthenticationPrincipal Jwt jwt) {
        return groupService.listMyGroups(CurrentUser.id(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDetail create(@AuthenticationPrincipal Jwt jwt,
                              @Valid @RequestBody CreateGroupRequest request) {
        return groupService.createGroup(CurrentUser.id(jwt), request.name());
    }

    @GetMapping("/{groupId}")
    public GroupDetail get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId) {
        return groupService.getGroup(groupId, CurrentUser.id(jwt));
    }

    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupDetail addMember(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId,
                                 @Valid @RequestBody AddMemberRequest request) {
        return groupService.addMember(groupId, CurrentUser.id(jwt), request.email());
    }
}
