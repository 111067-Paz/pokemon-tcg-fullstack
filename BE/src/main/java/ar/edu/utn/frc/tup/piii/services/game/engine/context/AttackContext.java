package ar.edu.utn.frc.tup.piii.services.game.engine.context;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.model.PokemonInPlay;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AttackContext {
    private final GameState gameState;
    private final PlayerState attackerPlayer;
    private final PlayerState defenderPlayer;
    private final PokemonInPlay activeAttacker;
    private final PokemonInPlay activeDefender;
    
    // We stub the chosen attack using a String or a minimal representation for MVP 
    private final String attackName;
    private final int baseDamage;

    private int calculatedDamage = 0;
    private boolean attackFailed = false;
    private boolean turnEnded = false;

    public AttackContext(GameState gameState, Long attackerId, String attackName, int baseDamage) {
        this.gameState = gameState;
        this.attackerPlayer = gameState.getPlayerState(attackerId);
        this.defenderPlayer = gameState.getOpponentState(attackerId);
        this.activeAttacker = attackerPlayer.getActivePokemon();
        this.activeDefender = defenderPlayer.getActivePokemon();
        this.attackName = attackName;
        this.baseDamage = baseDamage;
    }
}

