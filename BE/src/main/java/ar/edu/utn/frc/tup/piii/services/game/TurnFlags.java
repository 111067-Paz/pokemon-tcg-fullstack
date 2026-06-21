package ar.edu.utn.frc.tup.piii.services.game;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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

    public void reset() {
        this.hasDrawn = false;
        this.hasAttachedEnergy = false;
        this.hasRetreated = false;
        this.hasPlayedSupporter = false;
        this.hasPlayedStadium = false;
        this.hasAttacked = false;
        this.hasUsedAbility = false;
    }
}
