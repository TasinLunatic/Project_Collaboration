package com.projectkanban.service;

import com.projectkanban.dto.user.ChangePasswordRequest;
import com.projectkanban.dto.user.UpdateProfileRequest;
import com.projectkanban.dto.user.UserProfileDto;
import com.projectkanban.dto.user.UserSearchDto;
import com.projectkanban.entity.User;
import com.projectkanban.exception.BadRequestException;
import com.projectkanban.exception.ConflictException;
import com.projectkanban.exception.NotFoundException;
import com.projectkanban.mapper.UserMapper;
import com.projectkanban.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * The authenticated user's own account operations: view/edit profile,
 * change password, and the user search used when adding team members.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(Long userId) {
        return UserMapper.toProfile(requireUser(userId));
    }

    @Transactional
    public UserProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
        User user = requireUser(userId);

        userRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(existing -> !existing.getId().equals(userId))
                .ifPresent(existing -> {
                    throw new ConflictException("Email '" + request.email() + "' is already in use");
                });

        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        // Extended profile fields: blank values normalize to null.
        user.setPhone(normalize(request.phone()));
        user.setJobTitle(normalize(request.jobTitle()));
        user.setDepartment(normalize(request.department()));
        user.setLocation(normalize(request.location()));
        user.setBio(normalize(request.bio()));
        user.setGithubUrl(normalize(request.githubUrl()));
        user.setLinkedinUrl(normalize(request.linkedinUrl()));
        if (request.showEmail() != null) {
            user.setShowEmail(request.showEmail());
        }
        userRepository.save(user);
        return UserMapper.toProfile(user);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BadRequestException("New password and confirmation do not match");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<UserSearchDto> searchUsers(String query) {
        String q = query.trim();
        return userRepository
                .findTop10ByUsernameContainingIgnoreCaseOrFullNameContainingIgnoreCase(q, q)
                .stream().map(UserMapper::toSearch).toList();
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
