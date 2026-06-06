package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.TurnPhase;

public class MainPhaseState implements TurnPhaseState {

    @Override
    public boolean canDraw() {
        return false;
    }

    @Override
    public boolean canPlayBasicPokemon() {
        return true;
    }

    @Override
    public boolean canEvolve() {
        return true;
    }

    @Override
    public boolean canAttachEnergy() {
        return true;
    }

    @Override
    public boolean canPlayTrainer() {
        return true;
    }

    @Override
    public boolean canRetreat() {
        return true;
    }

    @Override
    public boolean canUseAbility() {
        return true;
    }

    @Override
    public boolean canAttack() {
        return true;
    }

    @Override
    public boolean canEndTurn() {
        return true;
    }

    @Override
    public TurnPhase getPhase() {
        return TurnPhase.MAIN;
    }
}

