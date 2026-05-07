package ar.edu.utn.frc.tup.piii.services.mapper;

import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for MatchEntity to DTOs.
 * 
 * <p>This mapper is responsible for converting MatchEntity objects to DTOs for API responses
 * and vice versa. It ensures that entities are not exposed directly to the API layer.</p>
 * 
 * <p>TODO: Update mapping logic when User/Deck entities are implemented to include proper entity references</p>
 */
@Component
public class MatchMapper {

    /**
     * Convert MatchEntity to MatchDTO.
     *
     * @param entity the match entity
     * @return the match DTO
     */
    public MatchDTO toDTO(MatchEntity entity) {
        return new MatchDTO(
                entity.getId(),
                entity.getStatus(),
                entity.getPlayer1Id(),
                entity.getPlayer2Id(),
                entity.getDeck1Id(),
                entity.getDeck2Id(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    /**
     * Convert MatchEntity to LobbyMatchDTO.
     *
     * @param entity the match entity
     * @return the lobby match DTO
     */
    public LobbyMatchDTO toLobbyDTO(MatchEntity entity) {
        return new LobbyMatchDTO(
                entity.getId(),
                entity.getStatus(),
                entity.getPlayer1Id(),
                entity.getCreatedAt()
        );
    }
}