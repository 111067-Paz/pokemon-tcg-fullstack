package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for {@link MatchEntity} to DTOs.
 *
 * <p>Extracts IDs and usernames from JPA relationships, ensuring
 * that entities are never exposed directly through the API layer.</p>
 */
@Component
public class MatchMapper {

    /**
     * Convert a {@link MatchEntity} to a {@link MatchDTO}.
     *
     * @param entity the match entity
     * @return the match DTO with player/deck IDs and usernames extracted
     */
    public MatchDTO toDTO(MatchEntity entity) {
        return new MatchDTO(
                entity.getId(),
                entity.getStatus(),
                entity.getPlayer1() != null ? entity.getPlayer1().getId() : null,
                entity.getPlayer1() != null ? entity.getPlayer1().getUsername() : null,
                entity.getPlayer2() != null ? entity.getPlayer2().getId() : null,
                entity.getPlayer2() != null ? entity.getPlayer2().getUsername() : null,
                entity.getDeck1() != null ? entity.getDeck1().getId() : null,
                entity.getDeck2() != null ? entity.getDeck2().getId() : null,
                entity.isPlayer1Ready(),
                entity.isPlayer2Ready(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getName()
        );
    }

    /**
     * Convert a {@link MatchEntity} to a {@link LobbyMatchDTO}.
     *
     * @param entity the match entity
     * @return the lobby match DTO with player1 ID and username extracted
     */
    public LobbyMatchDTO toLobbyDTO(MatchEntity entity) {
        return new LobbyMatchDTO(
                entity.getId(),
                entity.getStatus(),
                entity.getPlayer1() != null ? entity.getPlayer1().getId() : null,
                entity.getPlayer1() != null ? entity.getPlayer1().getUsername() : null,
                entity.getCreatedAt(),
                entity.getName()
        );
    }
}