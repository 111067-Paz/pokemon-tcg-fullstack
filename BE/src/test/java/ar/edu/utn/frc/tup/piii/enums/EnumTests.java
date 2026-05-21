package ar.edu.utn.frc.tup.piii.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnumTests {

  @Test
  @DisplayName("EnergyType: all 11 types exist")
  void energyType_allTypesExist() {
    EnergyType[] types = {
            EnergyType.FIRE,
            EnergyType.WATER,
            EnergyType.LIGHTNING,
            EnergyType.GRASS,
            EnergyType.PSYCHIC,
            EnergyType.FIGHTING,
            EnergyType.DARKNESS,
            EnergyType.METAL,
            EnergyType.FAIRY,
            EnergyType.DRAGON,
            EnergyType.COLORLESS
    };

    assertEquals(11, EnergyType.values().length);
    for (EnergyType type : types) {
      assertNotNull(type);
    }
  }

  @Test
  @DisplayName("EnergyType: invalid valueOf throws exception")
  void energyType_invalidValueOf() {
    assertThrows(IllegalArgumentException.class, () -> EnergyType.valueOf("INVALID"));
  }

  @Test
  @DisplayName("PokemonStage: all 5 stages exist")
  void pokemonStage_allStagesExist() {
    assertEquals(5, PokemonStage.values().length);
    assertNotNull(PokemonStage.BASIC);
    assertNotNull(PokemonStage.STAGE_1);
    assertNotNull(PokemonStage.STAGE_2);
    assertNotNull(PokemonStage.EX);
    assertNotNull(PokemonStage.MEGA);
  }

  @Test
  @DisplayName("PokemonStage: invalid valueOf throws exception")
  void pokemonStage_invalidValueOf() {
    assertThrows(IllegalArgumentException.class, () -> PokemonStage.valueOf("UNKNOWN"));
  }

  @Test
  @DisplayName("CardSupertype: all 3 supertypes exist")
  void cardSupertype_allSupertypesExist() {
    assertEquals(3, CardSupertype.values().length);
    assertNotNull(CardSupertype.POKEMON);
    assertNotNull(CardSupertype.ENERGY);
    assertNotNull(CardSupertype.TRAINER);
  }

  @Test
  @DisplayName("CardSupertype: invalid valueOf throws exception")
  void cardSupertype_invalidValueOf() {
    assertThrows(IllegalArgumentException.class, () -> CardSupertype.valueOf("UNKNOWN"));
  }

  @Test
  @DisplayName("TrainerSubtype: all 5 subtypes exist")
  void trainerSubtype_allSubtypesExist() {
    assertEquals(5, TrainerSubtype.values().length);
    assertNotNull(TrainerSubtype.ITEM);
    assertNotNull(TrainerSubtype.SUPPORTER);
    assertNotNull(TrainerSubtype.STADIUM);
    assertNotNull(TrainerSubtype.POKEMON_TOOL);
    assertNotNull(TrainerSubtype.ACE_SPEC);
  }

  @Test
  @DisplayName("TrainerSubtype: invalid valueOf throws exception")
  void trainerSubtype_invalidValueOf() {
    assertThrows(IllegalArgumentException.class, () -> TrainerSubtype.valueOf("UNKNOWN"));
  }

  @Test
  @DisplayName("EnergyType: comparisons work")
  void energyType_comparisons() {
    EnergyType fire1 = EnergyType.FIRE;
    EnergyType fire2 = EnergyType.FIRE;
    EnergyType water = EnergyType.WATER;

    assertEquals(fire1, fire2);
    assertNotEquals(fire1, water);
  }
}
