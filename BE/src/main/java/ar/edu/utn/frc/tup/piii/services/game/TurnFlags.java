package ar.edu.utn.frc.tup.piii.services.game;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TurnFlags {
    private boolean hasDrawn;
    private boolean hasAttachedEnergy;
    private boolean hasRetreated;
    private boolean hasPlayedSupporter;
    private boolean hasPlayedStadium;
    private boolean hasAttacked;
    private boolean hasUsedAbility;
    private List<UUID> usedAbilityPokemonIds = new ArrayList<>();

    public TurnFlags(boolean hasDrawn, boolean hasAttachedEnergy, boolean hasRetreated, boolean hasPlayedSupporter, boolean hasPlayedStadium, boolean hasAttacked, boolean hasUsedAbility) {
        this.hasDrawn = hasDrawn;
        this.hasAttachedEnergy = hasAttachedEnergy;
        this.hasRetreated = hasRetreated;
        this.hasPlayedSupporter = hasPlayedSupporter;
        this.hasPlayedStadium = hasPlayedStadium;
        this.hasAttacked = hasAttacked;
        this.hasUsedAbility = hasUsedAbility;
        this.usedAbilityPokemonIds = new java.util.ArrayList<>();
    }

    public void reset() {
        this.hasDrawn = false;
        this.hasAttachedEnergy = false;
        this.hasRetreated = false;
        this.hasPlayedSupporter = false;
        this.hasPlayedStadium = false;
        this.hasAttacked = false;
        this.hasUsedAbility = false;
        if (this.usedAbilityPokemonIds != null) {
            this.usedAbilityPokemonIds.clear();
        } else {
            this.usedAbilityPokemonIds = new ArrayList<>();
        }
    }
}
