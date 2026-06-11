package ar.edu.utn.frc.tup.piii.dtos.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import java.util.List;
import java.util.UUID;

public record PokemonInPlayDTO(
    UUID inPlayId,
    CardDTO baseCard,
    int currentHp,
    int damageCounters,
    List<CardDTO> attachedEnergies,
    CardDTO attachedTool,
    List<String> conditions,
    boolean isActive
) {}
