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
import com.projectkanban.repository.ProjectMemberRepository;
import com.projectkanban.repository.UserRepository;
import com.projectkanban.util.MimeTypes;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * The authenticated user's own account operations: view/edit profile,
 * change password, and the user search used when adding team members.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProjectMemberRepository memberRepository;
    private final FileStorageService fileStorageService;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       ProjectMemberRepository memberRepository,
                       FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.memberRepository = memberRepository;
        this.fileStorageService = fileStorageService;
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

    /**
     * Stores (or replaces) the user's profile picture. The previous file is
     * deleted when the extension (and therefore the file) changes.
     */
    @Transactional
    public UserProfileDto uploadAvatar(Long userId, MultipartFile file) {
        User user = requireUser(userId);

        FileStorageService.StoredFile stored =
                fileStorageService.validateAndStoreAvatar(userId, file);

        if (user.getAvatarPath() != null
                && !user.getAvatarPath().equals(stored.storagePath())) {
            fileStorageService.delete(user.getAvatarPath());
        }
        user.setAvatarPath(stored.storagePath());
        userRepository.save(user);

        return UserMapper.toProfile(user);
    }

    /** Removes the profile picture (file + metadata). */
    @Transactional
    public UserProfileDto deleteAvatar(Long userId) {
        User user = requireUser(userId);
        if (user.getAvatarPath() != null) {
            fileStorageService.delete(user.getAvatarPath());
            user.setAvatarPath(null);
            userRepository.save(user);
        }
        return UserMapper.toProfile(user);
    }

    /**
     * Serves a user's profile picture. Privacy rule: only the user themselves
     * or someone who shares at least one project with them may see it —
     * everyone else gets 404 (no information leak).
     */
    @Transactional(readOnly = true)
    public AvatarResult getAvatar(Long targetUserId, Long viewerId) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("Avatar not found"));

        boolean self = target.getId().equals(viewerId);
        if (!self && !memberRepository.shareProject(viewerId, targetUserId)) {
            throw new NotFoundException("Avatar not found");
        }
        if (target.getAvatarPath() == null) {
            throw new NotFoundException("Avatar not found");
        }

        String extension = target.getAvatarPath().substring(
                target.getAvatarPath().lastIndexOf('.') + 1).toLowerCase();
        return new AvatarResult(fileStorageService.load(target.getAvatarPath()),
                MimeTypes.forExtension(extension));
    }

    /** Internal result handed to the controller for the HTTP response. */
    public record AvatarResult(Resource resource, String contentType) {
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
