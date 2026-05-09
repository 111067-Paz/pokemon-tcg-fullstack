package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PokemonInPlay {
    private UUID inPlayId;
    private CardDTO baseCard;
    private int currentHp;
    private int damageCounters;
    private List<CardDTO> attachedEnergies = new ArrayList<>();
    private CardDTO attachedTool;
    private Set<SpecialCondition> conditions = new HashSet<>();
    private int turnEnteredPlay;
    private boolean isActive;
}
