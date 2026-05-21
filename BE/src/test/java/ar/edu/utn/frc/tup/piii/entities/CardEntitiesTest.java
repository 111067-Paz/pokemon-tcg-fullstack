package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CardEntitiesTest {

  private static final UUID CARD_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @Test
  @DisplayName("Card: initializeSubtypes creates empty list")
  void card_initializeSubtypes_createsList() {
    // GIVEN
    EnergyCard energyCard = new EnergyCard();
    energyCard.setSubtypes(null);

    // WHEN
    energyCard.initializeSubtypes();

    // THEN
    assertNotNull(energyCard.getSubtypes());
    assertTrue(energyCard.getSubtypes().isEmpty());
  }

  @Test
  @DisplayName("EnergyCard: getters and setters map fields")
  void energyCard_gettersSetters() {
    // GIVEN
    EnergyCard energyCard = new EnergyCard(
            EnergyType.LIGHTNING,
            true
    );

    // WHEN
    energyCard.setId(CARD_ID);
    energyCard.setApiId("e-1");
    energyCard.setName("Lightning Energy");
    energyCard.setImageUrlSmall("small.png");
    energyCard.setImageUrlLarge("large.png");
    energyCard.setSetCode("xy1");
    energyCard.setSetName("XY");
    energyCard.setSupertype(CardSupertype.ENERGY);
    energyCard.setSubtypes(new ArrayList<>());

    // THEN
    assertEquals(CARD_ID, energyCard.getId());
    assertEquals("e-1", energyCard.getApiId());
    assertEquals("Lightning Energy", energyCard.getName());
    assertEquals("small.png", energyCard.getImageUrlSmall());
    assertEquals("large.png", energyCard.getImageUrlLarge());
    assertEquals("xy1", energyCard.getSetCode());
    assertEquals("XY", energyCard.getSetName());
    assertEquals(CardSupertype.ENERGY, energyCard.getSupertype());
    assertNotNull(energyCard.getSubtypes());
    assertEquals(EnergyType.LIGHTNING, energyCard.getEnergyType());
    assertTrue(energyCard.getIsBasic());
  }

  @Test
  @DisplayName("EnergyCard: equals and hashCode are consistent")
  void energyCard_equalsAndHashCode() {
    // GIVEN
    EnergyCard energy1 = new EnergyCard(EnergyType.LIGHTNING, true);
    EnergyCard energy2 = new EnergyCard(EnergyType.LIGHTNING, true);
    energy1.setApiId("e-1");
    energy2.setApiId("e-1");

    // WHEN
    boolean equals = energy1.equals(energy2);

    // THEN
    assertTrue(equals);
    assertEquals(energy1.hashCode(), energy2.hashCode());
  }

  @Test
  @DisplayName("TrainerCard: getters and setters map fields")
  void trainerCard_gettersSetters() {
    // GIVEN
    TrainerCard trainerCard = new TrainerCard(
            TrainerSubtype.ITEM,
            "Heal 20 damage"
    );

    // WHEN
    trainerCard.setId(CARD_ID);
    trainerCard.setApiId("t-1");
    trainerCard.setName("Potion");
    trainerCard.setImageUrlSmall("small.png");
    trainerCard.setImageUrlLarge("large.png");
    trainerCard.setSetCode("xy1");
    trainerCard.setSetName("XY");
    trainerCard.setSupertype(CardSupertype.TRAINER);
    trainerCard.setSubtypes(List.of("Item"));

    // THEN
    assertEquals(CARD_ID, trainerCard.getId());
    assertEquals("t-1", trainerCard.getApiId());
    assertEquals("Potion", trainerCard.getName());
    assertEquals("small.png", trainerCard.getImageUrlSmall());
    assertEquals("large.png", trainerCard.getImageUrlLarge());
    assertEquals("xy1", trainerCard.getSetCode());
    assertEquals("XY", trainerCard.getSetName());
    assertEquals(CardSupertype.TRAINER, trainerCard.getSupertype());
    assertEquals(List.of("Item"), trainerCard.getSubtypes());
    assertEquals(TrainerSubtype.ITEM, trainerCard.getTrainerSubtype());
    assertEquals("Heal 20 damage", trainerCard.getEffectText());
  }

  @Test
  @DisplayName("TrainerCard: equals and hashCode are consistent")
  void trainerCard_equalsAndHashCode() {
    // GIVEN
    TrainerCard trainer1 = new TrainerCard(TrainerSubtype.ITEM, "Heal 20 damage");
    TrainerCard trainer2 = new TrainerCard(TrainerSubtype.ITEM, "Heal 20 damage");
    trainer1.setApiId("t-1");
    trainer2.setApiId("t-1");

    // WHEN
    boolean equals = trainer1.equals(trainer2);

    // THEN
    assertTrue(equals);
    assertEquals(trainer1.hashCode(), trainer2.hashCode());
  }

  @Test
  @DisplayName("PokemonCard: getters and setters map fields")
  void pokemonCard_gettersSetters() {
    // GIVEN
    PokemonCard pokemonCard = new PokemonCard(
            60,
            PokemonStage.BASIC,
            null,
            false,
            false,
            1,
            "Fire",
            2,
            "Water",
            -20,
            new ArrayList<>(),
            new ArrayList<>()
    );

    // WHEN
    pokemonCard.setId(CARD_ID);
    pokemonCard.setApiId("p-1");
    pokemonCard.setName("Pikachu");
    pokemonCard.setImageUrlSmall("small.png");
    pokemonCard.setImageUrlLarge("large.png");
    pokemonCard.setSetCode("xy1");
    pokemonCard.setSetName("XY");
    pokemonCard.setSupertype(CardSupertype.POKEMON);
    pokemonCard.setSubtypes(List.of("Basic"));

    // THEN
    assertEquals(CARD_ID, pokemonCard.getId());
    assertEquals("p-1", pokemonCard.getApiId());
    assertEquals("Pikachu", pokemonCard.getName());
    assertEquals("small.png", pokemonCard.getImageUrlSmall());
    assertEquals("large.png", pokemonCard.getImageUrlLarge());
    assertEquals("xy1", pokemonCard.getSetCode());
    assertEquals("XY", pokemonCard.getSetName());
    assertEquals(CardSupertype.POKEMON, pokemonCard.getSupertype());
    assertEquals(List.of("Basic"), pokemonCard.getSubtypes());
    assertEquals(60, pokemonCard.getHp());
    assertEquals(PokemonStage.BASIC, pokemonCard.getStage());
    assertNull(pokemonCard.getEvolvesFrom());
    assertFalse(pokemonCard.getIsEx());
    assertFalse(pokemonCard.getIsMega());
    assertEquals(1, pokemonCard.getRetreatCost());
    assertEquals("Fire", pokemonCard.getWeakness());
    assertEquals(2, pokemonCard.getWeaknessMult());
    assertEquals("Water", pokemonCard.getResistance());
    assertEquals(-20, pokemonCard.getResistanceValue());
    assertNotNull(pokemonCard.getAttacks());
    assertNotNull(pokemonCard.getAbilities());
  }
}
