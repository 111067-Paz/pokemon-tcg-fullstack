package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.TurnPhase;

public class BetweenTurnsPhaseState implements TurnPhaseState {

    @Override
    public boolean canDraw() {
        return false;
    }

    @Override
    public boolean canPlayBasicPokemon() {
        return false;
    }

    @Override
    public boolean canEvolve() {
        return false;
    }

    @Override
    public boolean canAttachEnergy() {
        return false;
    }

    @Override
    public boolean canPlayTrainer() {
        return false;
    }

    @Override
    public boolean canRetreat() {
        return false;
    }

    @Override
    public boolean canUseAbility() {
        return false;
    }

    @Override
    public boolean canAttack() {
        return false;
    }

    @Override
    public boolean canEndTurn() {
        return false;
    }

    @Override
    public TurnPhase getPhase() {
        return TurnPhase.BETWEEN_TURNS;
    }
}
