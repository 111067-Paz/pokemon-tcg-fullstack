package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;

import java.util.List;
import java.util.UUID;

/**
 * Factory to generate dummy CardDTO objects for tests.
 * Isolates construction details of CardDTO so changes in the CardDTO model
 * (e.g. from record to Lombok class with Builder) only require editing this file.
 */
public class CardDummyFactory {

    public static CardDTO createCard(String name, String supertype, List<String> subtypes) {
        // Current record constructor on feature/game-setup
        return new CardDTO(
            UUID.randomUUID(),
            UUID.randomUUID().toString(),
            name,
            supertype,
            subtypes,
            "http://example.com/small.png",
            "http://example.com/large.png",
            "xy1",
            "XY - Base Set"
        );
    }

    public static CardDTO createBasicPokemon(String name) {
        return createCard(name, "Pokemon", List.of("Basic"));
    }

    public static CardDTO createStage1Pokemon(String name) {
        return createCard(name, "Pokemon", List.of("Stage 1"));
    }

    public static CardDTO createEnergyCard(String name) {
        return createCard(name, "Energy", List.of("Basic"));
    }

    public static CardDTO createTrainerCard(String name) {
        return createCard(name, "Trainer", List.of("Item"));
    }
}
