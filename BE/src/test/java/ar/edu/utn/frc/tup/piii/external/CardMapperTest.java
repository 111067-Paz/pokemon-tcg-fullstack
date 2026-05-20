package ar.edu.utn.frc.tup.piii.external;

import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardMapperTest {

  private final CardMapper mapper = new CardMapper();

  @Test
  void toEntity_mapsPokemonCard_correctly() {
    PokemonTcgCardResponse pokemon = PokemonTcgCardResponse.builder()
        .id("p-1")
        .name("Pikachu")
        .supertype("Pokémon")
        .subtypes(List.of("Basic"))
        .hp("60")
        .set(new PokemonTcgCardResponse.SetResponse("xy1","XY1"))
        .images(new PokemonTcgCardResponse.ImageResponse("small","large"))
        .attacks(Collections.emptyList())
        .abilities(Collections.emptyList())
        .weaknesses(Collections.emptyList())
        .resistances(Collections.emptyList())
        .retreatCost(Collections.emptyList())
        .build();

    ar.edu.utn.frc.tup.piii.entities.Card c = mapper.toEntity(pokemon);
    assertNotNull(c);
    assertTrue(c instanceof PokemonCard);
  }

  @Test
  void toEntity_mapsEnergyCard_correctly() {
    PokemonTcgCardResponse energy = PokemonTcgCardResponse.builder()
        .id("e-1")
        .name("Energy")
        .supertype("Energy")
        .subtypes(Collections.emptyList())
        .images(new PokemonTcgCardResponse.ImageResponse("s","l"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1","XY1"))
        .build();

    ar.edu.utn.frc.tup.piii.entities.Card c = mapper.toEntity(energy);
    assertNotNull(c);
    assertTrue(c instanceof EnergyCard);
  }

  @Test
  void toEntity_mapsTrainerCard_correctly() {
    PokemonTcgCardResponse trainer = PokemonTcgCardResponse.builder()
        .id("t-1")
        .name("Item Card")
        .supertype("Trainer")
        .subtypes(List.of("Item"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1","XY1"))
        .images(new PokemonTcgCardResponse.ImageResponse("s","l"))
        .abilities(Collections.emptyList())
        .attacks(Collections.emptyList())
        .weaknesses(Collections.emptyList())
        .resistances(Collections.emptyList())
        .retreatCost(Collections.emptyList())
        .build();

    ar.edu.utn.frc.tup.piii.entities.Card c = mapper.toEntity(trainer);
    assertNotNull(c);
    assertTrue(c instanceof TrainerCard);
  }
}
