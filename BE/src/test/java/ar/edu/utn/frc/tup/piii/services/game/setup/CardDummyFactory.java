package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;

import java.util.List;
import java.util.UUID;

/**
 * Factory to generate dummy CardDTO objects for tests.
 * Isolates construction details of CardDTO so changes in the CardDTO model
 * (e.g. from record to Lombok class with Builder) only require editing this file.
 */
public class CardDummyFactory {

    public static CardDTO createCard(String name, CardSupertype supertype, List<String> subtypes) {
        return CardDTO.builder()
            .id(UUID.randomUUID())
            .apiId(UUID.randomUUID().toString())
            .name(name)
            .supertype(supertype)
            .subtypes(subtypes)
            .imageUrlSmall("http://example.com/small.png")
            .imageUrlLarge("http://example.com/large.png")
            .setCode("xy1")
            .setName("XY - Base Set")
            .build();
    }

    public static CardDTO createBasicPokemon(String name) {
        CardDTO card = createCard(name, CardSupertype.POKEMON, List.of("Basic"));
        card.setHp(60);
        return card;
    }

    public static CardDTO createStage1Pokemon(String name) {
        CardDTO card = createCard(name, CardSupertype.POKEMON, List.of("Stage 1"));
        card.setHp(90);
        return card;
    }

    public static CardDTO createEnergyCard(String name) {
        return createCard(name, CardSupertype.ENERGY, List.of("Basic"));
    }

    public static CardDTO createTrainerCard(String name) {
        return createCard(name, CardSupertype.TRAINER, List.of("Item"));
    }
}
