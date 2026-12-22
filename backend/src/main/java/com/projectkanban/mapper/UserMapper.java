package com.projectkanban.mapper;

import com.projectkanban.dto.auth.UserSummaryDto;
import com.projectkanban.dto.user.UserProfileDto;
import com.projectkanban.dto.user.UserSearchDto;
import com.projectkanban.entity.User;

/**
 * Hand-written entity -> DTO conversions (kept deliberately simple instead of
 * using a code-generation mapper, so every transformation is easy to explain).
 */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserSummaryDto toSummary(User user) {
        return new UserSummaryDto(user.getId(), user.getUsername(), user.getFullName());
    }

    public static UserProfileDto toProfile(User user) {
        return new UserProfileDto(user.getId(), user.getUsername(), user.getFullName(),
                user.getEmail(), user.getPhone(), user.getJobTitle(), user.getDepartment(),
                user.getLocation(), user.getBio(), user.getGithubUrl(), user.getLinkedinUrl(),
                user.getShowEmail(), user.getAvatarPath(), user.getCreatedAt());
    }

    public static UserSearchDto toSearch(User user) {
        return new UserSearchDto(user.getId(), user.getUsername(), user.getFullName());
    }
}
