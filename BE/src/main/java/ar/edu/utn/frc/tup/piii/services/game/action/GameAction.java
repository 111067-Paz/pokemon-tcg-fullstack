package ar.edu.utn.frc.tup.piii.services.game.action;

public sealed interface GameAction
        permits DrawCard, PlayBasicPokemon, AttachEnergy, PlayItem,
        PlaySupporter, PlayStadium, AttachTool, Retreat,
        UseAbility, DeclareAttack, EndTurn, EvolvePokemon, ResolveMulligan, SetupPlacement, Surrender {
}
