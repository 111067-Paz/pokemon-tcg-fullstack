package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.AttachEnergy;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class AttachEnergyRequest extends GameActionRequest {

    private String energyCardId;
    private Long targetPokemonId;

    public AttachEnergyRequest() {
        super(GameActionType.ATTACH_ENERGY);
    }

    public AttachEnergyRequest(String energyCardId, Long targetPokemonId) {
        this();
        this.energyCardId = energyCardId;
        this.targetPokemonId = targetPokemonId;
    }

    public String getEnergyCardId() {
        return energyCardId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public AttachEnergy toAction() {
        return new AttachEnergy(energyCardId, targetPokemonId);
    }
}
