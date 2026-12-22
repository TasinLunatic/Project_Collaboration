package com.projectkanban.controller;

import com.projectkanban.dto.common.MessageResponse;
import com.projectkanban.dto.user.ChangePasswordRequest;
import com.projectkanban.dto.user.UpdateProfileRequest;
import com.projectkanban.dto.user.UserProfileDto;
import com.projectkanban.dto.user.UserSearchDto;
import com.projectkanban.service.UserService;
import com.projectkanban.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@Validated
@Tag(name = "User Profile", description = "The current user's account and user search")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get my profile")
    public UserProfileDto me() {
        return userService.getProfile(SecurityUtils.currentUserId());
    }

    @PutMapping("/me")
    @Operation(summary = "Update my full name and email")
    public UserProfileDto updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/me/password")
    @Operation(summary = "Change my password (current password required)")
    public MessageResponse changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.currentUserId(), request);
        return new MessageResponse("Password changed successfully");
    }

    /**
     * Search box used by Team Leaders when adding members.
     * Returns only minimal public info (id, username, full name).
     */
    @GetMapping("/search")
    @Operation(summary = "Search users by username or full name (max 10 results)")
    public List<UserSearchDto> search(
            @RequestParam @Size(min = 2, max = 50,
                    message = "Search query must be 2-50 characters") String q) {
        return userService.searchUsers(q);
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or replace my profile picture (PNG/JPG, max 2 MB)")
    public UserProfileDto uploadAvatar(@RequestParam("file") MultipartFile file) {
        return userService.uploadAvatar(SecurityUtils.currentUserId(), file);
    }

    @DeleteMapping("/me/avatar")
    @Operation(summary = "Remove my profile picture")
    public UserProfileDto deleteAvatar() {
        return userService.deleteAvatar(SecurityUtils.currentUserId());
    }

    /**
     * Profile picture, visible only to project-mates (and the user
     * themselves); no-store so replaced pictures never show stale.
     */
    @GetMapping("/{userId}/avatar")
    @Operation(summary = "A user's profile picture (project-mates only)")
    public ResponseEntity<Resource> avatar(@PathVariable Long userId) {
        UserService.AvatarResult result =
                userService.getAvatar(userId, SecurityUtils.currentUserId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(result.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(result.resource());
    }
}
