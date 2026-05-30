package ar.edu.utn.frc.tup.piii.dtos.game.action;

public sealed interface GameAction
        permits DrawCard, PlayBasicPokemon, AttachEnergy, PlayItem,
        PlaySupporter, PlayStadium, AttachTool, Retreat,
        UseAbility, DeclareAttack, EndTurn {
}
