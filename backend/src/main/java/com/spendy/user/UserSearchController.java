package com.spendy.user;

import com.spendy.common.api.ApiResponse;
import com.spendy.group.GroupDTOs;
import com.spendy.group.GroupService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Searches registered users when adding members to a new group. */
@RestController
public class UserSearchController {
    private final UserRepository users;
    private final GroupService groups;

    public UserSearchController(UserRepository users, GroupService groups) {
        this.users = users;
        this.groups = groups;
    }

    @GetMapping("/api/users/search")
    public ResponseEntity<Map<String, Object>> search(@AuthenticationPrincipal UUID userId,
                                                      @RequestParam("q") String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        if (query.length() < 2) {
            return ResponseEntity.ok(ApiResponse.data(List.of()));
        }
        List<GroupDTOs.UserSearchRes> results = users.searchUsers(query, userId).stream()
            .limit(10)
            .map(u -> new GroupDTOs.UserSearchRes(u.id, u.displayName, u.email,
                GroupService.initials(u.displayName)))
            .toList();
        return ResponseEntity.ok(ApiResponse.data(results));
    }
}
