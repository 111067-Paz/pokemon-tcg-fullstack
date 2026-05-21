package ar.edu.utn.frc.tup.piii.external;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class PokemonTcgResponseTest {

  @Test
  @DisplayName("PokemonTcgCardResponse: no-args constructor sets nulls")
  void pokemonTcgCardResponse_noArgsConstructor() {
    // GIVEN
    PokemonTcgCardResponse card = new PokemonTcgCardResponse();

    // THEN
    assertNull(card.getId());
    assertNull(card.getName());
    assertNull(card.getSupertype());
    assertNull(card.getSubtypes());
  }

  @Test
  @DisplayName("PokemonTcgApiResponse: builder and getters map fields")
  void pokemonTcgApiResponse_builderMapsFields() {
    // GIVEN
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder()
            .id("c-1")
            .name("Sample Card")
            .supertype("Pokémon")
            .build();

    // WHEN
    PokemonTcgApiResponse response = PokemonTcgApiResponse.builder()
            .data(List.of(card))
            .page(1)
            .pageSize(20)
            .count(1)
            .totalCount(100)
            .build();

    // THEN
    assertEquals(1, response.getData().size());
    assertEquals(1, response.getPage());
    assertEquals(20, response.getPageSize());
    assertEquals(1, response.getCount());
    assertEquals(100, response.getTotalCount());
    assertEquals("Sample Card", response.getData().get(0).getName());
  }

  @Test
  @DisplayName("PokemonTcgCardResponse: nested DTOs map fields")
  void pokemonTcgCardResponse_nestedDtos() {
    // GIVEN
    PokemonTcgCardResponse.AttackResponse attack = PokemonTcgCardResponse.AttackResponse.builder()
            .name("Thunderbolt")
            .cost(List.of("Lightning", "Colorless"))
            .damage("100")
            .text("Deal 100 damage")
            .build();

    PokemonTcgCardResponse.AbilityResponse ability = PokemonTcgCardResponse.AbilityResponse.builder()
            .name("Static")
            .text("Prevents attacks")
            .type("Poké-Body")
            .build();

    PokemonTcgCardResponse.EffectResponse weakness = PokemonTcgCardResponse.EffectResponse.builder()
            .type("Fire")
            .value("×2")
            .build();

    PokemonTcgCardResponse.EffectResponse resistance = PokemonTcgCardResponse.EffectResponse.builder()
            .type("Water")
            .value("-20")
            .build();

    PokemonTcgCardResponse.ImageResponse images = PokemonTcgCardResponse.ImageResponse.builder()
            .small("small.png")
            .large("large.png")
            .build();

    PokemonTcgCardResponse.SetResponse set = PokemonTcgCardResponse.SetResponse.builder()
            .id("xy1")
            .name("XY1")
            .build();

    // WHEN
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder()
            .id("c-1")
            .name("Sample Card")
            .supertype("Pokémon")
            .subtypes(List.of("Basic"))
            .hp("60")
            .evolvesFrom(null)
            .attacks(List.of(attack))
            .abilities(List.of(ability))
            .weaknesses(List.of(weakness))
            .resistances(List.of(resistance))
            .retreatCost(List.of("Colorless"))
            .images(images)
            .set(set)
            .build();

    // THEN
    assertEquals("c-1", card.getId());
    assertEquals("Sample Card", card.getName());
    assertEquals("Pokémon", card.getSupertype());
    assertEquals(List.of("Basic"), card.getSubtypes());
    assertEquals("60", card.getHp());
    assertNull(card.getEvolvesFrom());
    assertEquals(1, card.getAttacks().size());
    assertEquals(1, card.getAbilities().size());
    assertEquals(1, card.getWeaknesses().size());
    assertEquals(1, card.getResistances().size());
    assertEquals(1, card.getRetreatCost().size());
    assertEquals("Thunderbolt", card.getAttacks().get(0).getName());
    assertEquals("Static", card.getAbilities().get(0).getName());
    assertEquals("Fire", card.getWeaknesses().get(0).getType());
    assertEquals("Water", card.getResistances().get(0).getType());
    assertEquals("small.png", card.getImages().getSmall());
    assertEquals("XY1", card.getSet().getName());
  }

  @Test
  @DisplayName("PokemonTcgCardResponse: nested DTO setters/getters work")
  void pokemonTcgCardResponse_nestedDtoSettersGetters() {
    // GIVEN
    PokemonTcgCardResponse.AttackResponse attack = new PokemonTcgCardResponse.AttackResponse();
    PokemonTcgCardResponse.AbilityResponse ability = new PokemonTcgCardResponse.AbilityResponse();
    PokemonTcgCardResponse.EffectResponse weakness = new PokemonTcgCardResponse.EffectResponse();
    PokemonTcgCardResponse.EffectResponse resistance = new PokemonTcgCardResponse.EffectResponse();
    PokemonTcgCardResponse.ImageResponse images = new PokemonTcgCardResponse.ImageResponse();
    PokemonTcgCardResponse.SetResponse set = new PokemonTcgCardResponse.SetResponse();

    // WHEN
    attack.setName("Thunderbolt");
    attack.setCost(List.of("Lightning"));
    attack.setDamage("100");
    attack.setText("Deal 100 damage");

    ability.setName("Static");
    ability.setText("Prevents attacks");
    ability.setType("Poké-Body");

    weakness.setType("Fire");
    weakness.setValue("×2");

    resistance.setType("Water");
    resistance.setValue("-20");

    images.setSmall("small.png");
    images.setLarge("large.png");

    set.setId("xy1");
    set.setName("XY1");

    // THEN
    assertEquals("Thunderbolt", attack.getName());
    assertEquals(List.of("Lightning"), attack.getCost());
    assertEquals("100", attack.getDamage());
    assertEquals("Deal 100 damage", attack.getText());

    assertEquals("Static", ability.getName());
    assertEquals("Prevents attacks", ability.getText());
    assertEquals("Poké-Body", ability.getType());

    assertEquals("Fire", weakness.getType());
    assertEquals("×2", weakness.getValue());

    assertEquals("Water", resistance.getType());
    assertEquals("-20", resistance.getValue());

    assertEquals("small.png", images.getSmall());
    assertEquals("large.png", images.getLarge());

    assertEquals("xy1", set.getId());
    assertEquals("XY1", set.getName());
  }

  @Test
  @DisplayName("PokemonTcgCardResponse: builder sets null collections safely")
  void pokemonTcgCardResponse_builderWithNullCollections() {
    // GIVEN
    PokemonTcgCardResponse card = PokemonTcgCardResponse.builder()
            .id("c-2")
            .name("Empty Card")
            .attacks(null)
            .abilities(null)
            .weaknesses(null)
            .resistances(null)
            .retreatCost(null)
            .build();

    // THEN
    assertEquals("c-2", card.getId());
    assertEquals("Empty Card", card.getName());
    assertNull(card.getAttacks());
    assertNull(card.getAbilities());
    assertNull(card.getWeaknesses());
    assertNull(card.getResistances());
    assertNull(card.getRetreatCost());
  }
}
