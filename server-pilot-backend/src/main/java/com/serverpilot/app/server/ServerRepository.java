package com.serverpilot.app.server;

import com.serverpilot.app.server.entity.ServerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Provides database operations for {@link ServerEntity}.
 *
 * <p>Spring Data generates the SQL for all methods at startup. No implementation class needed.</p>
 *
 * @author karthicknathan
 * @since 12 Sep, 2026
 */
public interface ServerRepository extends JpaRepository<ServerEntity, Long> {
    /**
     * Retrieves all server records associated with a specific user.
     *
     * @param userId The unique id of the user.
     *
     * @return A list of servers owned or configured by the user.
     */
    List<ServerEntity> findByUserId(Long userId);

    /**
     * Retrieves a server record by its ID and the associated user's ID.
     *
     * @param id     Ihe unique id of the server.
     * @param userId The unique id of the user.
     *
     * @return An {@link Optional} containing the server if found. Otherwise, empty.
     */
    Optional<ServerEntity> findByIdAndUserId(Long id, Long userId);
}