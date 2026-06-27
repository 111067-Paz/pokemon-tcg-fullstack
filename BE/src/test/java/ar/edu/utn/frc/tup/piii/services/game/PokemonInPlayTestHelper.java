package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;

/**
 * Test utility for building {@link PokemonInPlay} instances without relying on
 * the removed backward-compatible constructor.
 */
public final class PokemonInPlayTestHelper {

    private PokemonInPlayTestHelper() {}

    /**
     * Creates a simple {@link PokemonInPlay} using the canonical constructor.
     *
     * @param hp      starting HP
     * @param isEx    whether the card is an EX
     * @param name    card name
     * @param type    energy type string (e.g. "Fire", "Water"); {@code null} is accepted
     * @return a fully initialised {@link PokemonInPlay}
     */
    public static PokemonInPlay make(int hp, boolean isEx, String name, String type) {
        EnergyType energyEnum = null;
        if (type != null) {
            try {
                energyEnum = EnergyType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // Unknown type string — leave null
            }
        }

        CardDTO dto = CardDTO.builder()
                .name(name)
                .hp(hp)
                .supertype(CardSupertype.POKEMON)
                .pokemonType(energyEnum)
                .isEx(isEx)
                .isMega(false)
                .build();

        CardInstance card = new CardInstance(UUID.randomUUID(), dto);

        PokemonInPlay pip = new PokemonInPlay();
        pip.setInPlayId(UUID.randomUUID());
        pip.setBaseCard(card);
        pip.setCurrentHp(hp);
        pip.setDamageCounters(0);
        pip.setAttachedEnergies(new ArrayList<>());
        pip.setAttachedTool(null);
        pip.setPreEvolutions(new ArrayList<>());
        pip.setConditions(new HashSet<>());
        pip.setTurnEnteredPlay(0);
        pip.setActive(false);
        return pip;
    }
}
