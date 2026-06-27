package ar.edu.utn.frc.tup.piii.services.game.engine.context;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class AttackContext {
    private final List<GameEvent> events = new ArrayList<>();
    private final GameState gameState;
    private final PlayerState attackerPlayer;
    private final PlayerState defenderPlayer;
    private final PokemonInPlay activeAttacker;
    private final PokemonInPlay activeDefender;
    
    private final String attackName;
    private int baseDamage;
    private final String effectText;

    private int calculatedDamage = 0;
    private boolean attackFailed = false;
    private boolean turnEnded = false;
    private Long targetPokemonId;
    private Integer chosenAttackIndex;
    private Boolean chooseOption;
    private List<Long> targetPokemonIds;

    public AttackContext(GameState gameState, Long attackerId, String attackName, int baseDamage) {
        this(gameState, attackerId, attackName, baseDamage, null);
    }

    public AttackContext(GameState gameState, Long attackerId, String attackName, int baseDamage, String effectText) {
        this.gameState = gameState;
        if (gameState.getPlayer1State() != null && gameState.getPlayer1State().getUserId().equals(attackerId)) {
            this.attackerPlayer = gameState.getPlayer1State();
            this.defenderPlayer = gameState.getPlayer2State();
        } else {
            this.attackerPlayer = gameState.getPlayer2State();
            this.defenderPlayer = gameState.getPlayer1State();
        }
        this.activeAttacker = attackerPlayer != null ? attackerPlayer.getActivePokemon() : null;
        this.activeDefender = defenderPlayer != null ? defenderPlayer.getActivePokemon() : null;
        this.attackName = attackName;
        this.baseDamage = baseDamage;
        this.effectText = effectText;
    }
}

