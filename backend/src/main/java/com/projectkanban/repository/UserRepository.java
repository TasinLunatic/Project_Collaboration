package com.projectkanban.repository;

import com.projectkanban.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Login lookup: the login form accepts the username OR the email
     * (case-insensitive, matching the _ci collation of MySQL).
     */
    @Query("select u from User u where lower(u.username) = lower(:login) or lower(u.email) = lower(:login)")
    Optional<User> findByUsernameOrEmailIgnoreCase(@Param("login") String login);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    /** Lightweight lookup used by the "add member" search box (max 10 results). */
    List<User> findTop10ByUsernameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
            String username, String fullName);
}
