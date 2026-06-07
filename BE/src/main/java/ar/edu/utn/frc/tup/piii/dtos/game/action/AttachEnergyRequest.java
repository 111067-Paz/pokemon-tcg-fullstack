package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.AttachEnergy;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class AttachEnergyRequest extends GameActionRequest {

    private UUID energyCardId;
    private Long targetPokemonId;

    public AttachEnergyRequest() {
        super(GameActionType.ATTACH_ENERGY);
    }

    public AttachEnergyRequest(UUID energyCardId, Long targetPokemonId) {
        this();
        this.energyCardId = energyCardId;
        this.targetPokemonId = targetPokemonId;
    }

    public UUID getEnergyCardId() {
        return energyCardId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public AttachEnergy toAction() {
        return new AttachEnergy(energyCardId != null ? energyCardId.toString() : null, targetPokemonId);
    }
}
