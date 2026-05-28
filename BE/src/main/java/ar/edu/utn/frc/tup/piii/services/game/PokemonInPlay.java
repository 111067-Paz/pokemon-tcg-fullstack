package ar.edu.utn.frc.tup.piii.services.game;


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
    private CardInstance baseCard;
    private int currentHp;
    private int damageCounters;
    private List<CardInstance> attachedEnergies = new ArrayList<>();
    private CardInstance attachedTool;
    private Set<SpecialCondition> conditions = new HashSet<>();
    private int turnEnteredPlay;
    private boolean isActive;
}
