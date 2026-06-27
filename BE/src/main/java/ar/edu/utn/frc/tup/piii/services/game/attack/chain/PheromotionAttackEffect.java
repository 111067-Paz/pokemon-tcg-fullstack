package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class PheromotionAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Pheromotion".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player == null) {
            return;
        }

        CardInstance foundPokemon = null;
        List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
        for (CardInstance cardInstance : tempDeck) {
            CardDTO def = cardInstance.getCardDefinition();
            if (def != null && def.getSupertype() == CardSupertype.POKEMON && def.getPokemonType() == EnergyType.GRASS) {
                foundPokemon = cardInstance;
                break;
            }
        }

        if (foundPokemon != null) {
            player.getDeck().remove(foundPokemon);
            player.getHand().add(foundPokemon);
        }

        List<CardInstance> remainingDeck = new ArrayList<>(player.getDeck());
        Collections.shuffle(remainingDeck);
        player.setDeck(new ArrayDeque<>(remainingDeck));
    }
}
