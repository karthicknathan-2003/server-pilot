package com.serverpilot.app.user;

import com.serverpilot.app.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Repository interface for managing {@code UserEntity} persistence operations.
 * Provides methods for user retrieval and existence checks by username.
 *
 * @author karthicknathan
 * @since Dec 05, 2026
 */
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    /**
     * Finds a user by their username.
     *
     * @param username The username to search.
     *
     * @return An {@code Optional} containing the {@code UserEntity} if found,
     * empty otherwise.
     */
    Optional<UserEntity> findByUsername(String username);

    /**
     * Checks if a user exists with the specified username.
     *
     * @param username The username to check.
     *
     * @return True if a user with the username exists, false otherwise.
     */
    boolean existsByUsername(String username);
}