package ar.edu.utn.frc.tup.piii.services.game.turn;


public interface TurnPhaseState {

    boolean canDraw();
    boolean canPlayBasicPokemon();
    boolean canEvolve();
    boolean canAttachEnergy();
    boolean canPlayTrainer();
    boolean canRetreat();
    boolean canUseAbility();
    boolean canAttack();
    boolean canEndTurn();

    ar.edu.utn.frc.tup.piii.enums.TurnPhase getPhase();
}

