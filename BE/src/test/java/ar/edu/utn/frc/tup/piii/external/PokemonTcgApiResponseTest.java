package ar.edu.utn.frc.tup.piii.external;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokemonTcgApiResponseTest {

    @Test
    void testPokemonTcgApiResponseAndCardResponse() {
        PokemonTcgCardResponse.AttackResponse attack = PokemonTcgCardResponse.AttackResponse.builder()
                .name("Thunderbolt")
                .cost(List.of("Lightning", "Colorless"))
                .damage("30")
                .text("Discard energy.")
                .build();

        assertEquals("Thunderbolt", attack.getName());
        assertEquals("30", attack.getDamage());
        assertEquals("Discard energy.", attack.getText());
        assertEquals(2, attack.getCost().size());

        PokemonTcgCardResponse.AbilityResponse ability = PokemonTcgCardResponse.AbilityResponse.builder()
                .name("Static")
                .text("Paralyze attacker.")
                .type("Ability")
                .build();

        assertEquals("Static", ability.getName());
        assertEquals("Paralyze attacker.", ability.getText());
        assertEquals("Ability", ability.getType());

        PokemonTcgCardResponse.EffectResponse weakness = PokemonTcgCardResponse.EffectResponse.builder()
                .type("Fighting")
                .value("x2")
                .build();

        assertEquals("Fighting", weakness.getType());
        assertEquals("x2", weakness.getValue());

        PokemonTcgCardResponse.ImageResponse images = PokemonTcgCardResponse.ImageResponse.builder()
                .small("smallUrl")
                .large("largeUrl")
                .build();

        assertEquals("smallUrl", images.getSmall());
        assertEquals("largeUrl", images.getLarge());

        PokemonTcgCardResponse.SetResponse set = PokemonTcgCardResponse.SetResponse.builder()
                .id("xy1")
                .name("XY")
                .build();

        assertEquals("xy1", set.getId());
        assertEquals("XY", set.getName());

        PokemonTcgCardResponse card = PokemonTcgCardResponse.builder()
                .id("xy1-1")
                .name("Pikachu")
                .supertype("Pokémon")
                .subtypes(List.of("Basic"))
                .types(List.of("Lightning"))
                .hp("60")
                .evolvesFrom("Pichu")
                .attacks(List.of(attack))
                .abilities(List.of(ability))
                .weaknesses(List.of(weakness))
                .resistances(new ArrayList<>())
                .retreatCost(List.of("Colorless"))
                .images(images)
                .rules(new ArrayList<>())
                .set(set)
                .build();

        assertEquals("xy1-1", card.getId());
        assertEquals("Pikachu", card.getName());
        assertEquals("Pokémon", card.getSupertype());
        assertEquals("Basic", card.getSubtypes().get(0));
        assertEquals("Lightning", card.getTypes().get(0));
        assertEquals("60", card.getHp());
        assertEquals("Pichu", card.getEvolvesFrom());
        assertEquals(attack, card.getAttacks().get(0));
        assertEquals(ability, card.getAbilities().get(0));
        assertEquals(weakness, card.getWeaknesses().get(0));
        assertTrue(card.getResistances().isEmpty());
        assertEquals("Colorless", card.getRetreatCost().get(0));
        assertEquals(images, card.getImages());
        assertTrue(card.getRules().isEmpty());
        assertEquals(set, card.getSet());

        PokemonTcgApiResponse response = PokemonTcgApiResponse.builder()
                .data(List.of(card))
                .page(1)
                .pageSize(250)
                .count(1)
                .totalCount(1)
                .build();

        assertEquals(1, response.getData().size());
        assertEquals("xy1-1", response.getData().get(0).getId());
        assertEquals(1, response.getPage());
        assertEquals(250, response.getPageSize());
        assertEquals(1, response.getCount());
        assertEquals(1, response.getTotalCount());

        // Test NoArgsConstructor and setter/getter/toString/equals/hashCode
        PokemonTcgApiResponse r2 = new PokemonTcgApiResponse();
        r2.setPage(1);
        assertEquals(1, r2.getPage());
        assertNotNull(r2.toString());

        PokemonTcgCardResponse.AttackResponse a2 = new PokemonTcgCardResponse.AttackResponse();
        a2.setName("Volt Tackle");
        assertEquals("Volt Tackle", a2.getName());
        assertNotNull(a2.toString());

        PokemonTcgCardResponse.AbilityResponse ab2 = new PokemonTcgCardResponse.AbilityResponse();
        ab2.setName("Overgrow");
        assertEquals("Overgrow", ab2.getName());
        assertNotNull(ab2.toString());

        PokemonTcgCardResponse.EffectResponse e2 = new PokemonTcgCardResponse.EffectResponse();
        e2.setType("Fire");
        assertEquals("Fire", e2.getType());
        assertNotNull(e2.toString());

        PokemonTcgCardResponse.ImageResponse i2 = new PokemonTcgCardResponse.ImageResponse();
        i2.setSmall("small");
        assertEquals("small", i2.getSmall());
        assertNotNull(i2.toString());

        PokemonTcgCardResponse.SetResponse s2 = new PokemonTcgCardResponse.SetResponse();
        s2.setId("set");
        assertEquals("set", s2.getId());
        assertNotNull(s2.toString());

        PokemonTcgCardResponse c2 = new PokemonTcgCardResponse();
        c2.setId("id");
        assertEquals("id", c2.getId());
        assertNotNull(c2.toString());
    }
}
