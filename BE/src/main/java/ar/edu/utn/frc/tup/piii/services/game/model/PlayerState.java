package ar.edu.utn.frc.tup.piii.services.game.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class PlayerState {
    private Long userId;
    // Keeping it simple for the combat MVP
    private int prizeCards;
    private int deckCount; // Added for deck-out check
    private PokemonInPlay activePokemon;
    private List<PokemonInPlay> bench;

    public PlayerState(Long userId, int prizeCardsCount) {
        this.userId = userId;
        this.prizeCards = prizeCardsCount;
        this.deckCount = 60; // default value, will be updated by deck service
        this.bench = new ArrayList<>();
    }

    public void takePrizeCards(int count) {
        this.prizeCards = Math.max(0, this.prizeCards - count);
    }

    public void drawCard() {
        if (this.deckCount > 0) {
            this.deckCount--;
            // TODO: Cuando el equipo de Deck/Mano termine su parte, 
            // acá se mueve la Card del deck (List) a la hand (List).
        }
    }

    public boolean hasPokemonInPlay() {
        return activePokemon != null || !bench.isEmpty();
    }
}
