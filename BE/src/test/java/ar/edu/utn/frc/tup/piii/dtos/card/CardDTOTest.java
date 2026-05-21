package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CardDTOTest {

  private static final UUID CARD_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @Test
  @DisplayName("CardDTO: creates Pokemon card with all fields")
  void pokemonCardDTO_allFields() {
    AttackDTO attack = new AttackDTO(
            1L,
            "Thunderbolt",
            100,
            List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING, EnergyType.COLORLESS),
            "100 damage"
    );
    AbilityDTO ability = new AbilityDTO(1L, "Static", "Poké-Body", "Prevents attacks");

    CardDTO dto = CardDTO.builder()
            .id(CARD_ID)
            .apiId("p-001")
            .name("Pikachu")
            .supertype(CardSupertype.POKEMON)
            .subtypes(List.of("Basic", "Electric"))
            .imageUrlSmall("https://example.com/small.png")
            .imageUrlLarge("https://example.com/large.png")
            .setCode("xy1")
            .setName("XY")
            .hp(60)
            .stage(PokemonStage.BASIC)
            .evolvesFrom(null)
            .isEx(false)
            .isMega(false)
            .retreatCost(1)
            .weakness(null)
            .resistance(null)
            .attacks(List.of(attack))
            .abilities(List.of(ability))
            .build();

    assertEquals(CARD_ID, dto.getId());
    assertEquals("Pikachu", dto.getName());
    assertEquals(CardSupertype.POKEMON, dto.getSupertype());
    assertEquals(60, dto.getHp());
    assertEquals(1, dto.getAttacks().size());
    assertEquals(1, dto.getAbilities().size());
    assertEquals("Thunderbolt", dto.getAttacks().get(0).getName());
    assertEquals("Static", dto.getAbilities().get(0).getName());
  }

  @Test
  @DisplayName("CardDTO: creates Energy card")
  void energyCardDTO_creation() {
    CardDTO dto = CardDTO.builder()
            .id(CARD_ID)
            .apiId("e-001")
            .name("Lightning Energy")
            .supertype(CardSupertype.ENERGY)
            .subtypes(List.of())
            .imageUrlSmall("https://example.com/small.png")
            .imageUrlLarge("https://example.com/large.png")
            .setCode("xy1")
            .setName("XY")
            .energyType(EnergyType.LIGHTNING)
            .isBasic(true)
            .attacks(List.of())
            .abilities(List.of())
            .build();

    assertEquals(CARD_ID, dto.getId());
    assertEquals("Lightning Energy", dto.getName());
    assertEquals(CardSupertype.ENERGY, dto.getSupertype());
    assertEquals(EnergyType.LIGHTNING, dto.getEnergyType());
    assertTrue(dto.getIsBasic());
  }

  @Test
  @DisplayName("CardDTO: creates Trainer card")
  void trainerCardDTO_creation() {
    CardDTO dto = CardDTO.builder()
            .id(CARD_ID)
            .apiId("t-001")
            .name("Potion")
            .supertype(CardSupertype.TRAINER)
            .subtypes(List.of("Item"))
            .imageUrlSmall("https://example.com/small.png")
            .imageUrlLarge("https://example.com/large.png")
            .setCode("xy1")
            .setName("XY")
            .trainerSubtype(TrainerSubtype.ITEM)
            .effectText("Heal 20 damage from your Active Pokémon")
            .attacks(List.of())
            .abilities(List.of())
            .build();

    assertEquals(CARD_ID, dto.getId());
    assertEquals("Potion", dto.getName());
    assertEquals(CardSupertype.TRAINER, dto.getSupertype());
    assertEquals(TrainerSubtype.ITEM, dto.getTrainerSubtype());
    assertEquals("Heal 20 damage from your Active Pokémon", dto.getEffectText());
  }

  @Test
  @DisplayName("CardDTO: supports all energy types XY ruleset")
  void energyCardDTO_allEnergyTypes() {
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

    for (EnergyType type : types) {
      CardDTO dto = CardDTO.builder()
              .id(CARD_ID)
              .name(type.toString() + " Energy")
              .supertype(CardSupertype.ENERGY)
              .energyType(type)
              .isBasic(true)
              .build();

      assertEquals(type, dto.getEnergyType());
    }
  }

  @Test
  @DisplayName("CardDTO: supports all trainer subtypes")
  void trainerCardDTO_allSubtypes() {
    TrainerSubtype[] subtypes = {TrainerSubtype.ITEM, TrainerSubtype.SUPPORTER, TrainerSubtype.STADIUM};

    for (TrainerSubtype subtype : subtypes) {
      CardDTO dto = CardDTO.builder()
              .id(CARD_ID)
              .name("Test Card")
              .supertype(CardSupertype.TRAINER)
              .trainerSubtype(subtype)
              .build();

      assertEquals(subtype, dto.getTrainerSubtype());
    }
  }

  @Test
  @DisplayName("CardDTO: supports all Pokemon stages")
  void pokemonCardDTO_allStages() {
    PokemonStage[] stages = {
            PokemonStage.BASIC,
            PokemonStage.STAGE_1,
            PokemonStage.STAGE_2
    };

    for (PokemonStage stage : stages) {
      CardDTO dto = CardDTO.builder()
              .id(CARD_ID)
              .name("Test Pokemon")
              .supertype(CardSupertype.POKEMON)
              .stage(stage)
              .build();

      assertEquals(stage, dto.getStage());
    }
  }

  @Test
  @DisplayName("CardDTO: Pokemon with EX flag")
  void pokemonCardDTO_withExFlag() {
    CardDTO dto = CardDTO.builder()
            .id(CARD_ID)
            .name("Pikachu EX")
            .supertype(CardSupertype.POKEMON)
            .isEx(true)
            .build();

    assertTrue(dto.getIsEx());
  }

  @Test
  @DisplayName("CardDTO: Pokemon with Mega flag")
  void pokemonCardDTO_withMegaFlag() {
    CardDTO dto = CardDTO.builder()
            .id(CARD_ID)
            .name("Mega Charizard X")
            .supertype(CardSupertype.POKEMON)
            .isMega(true)
            .build();

    assertTrue(dto.getIsMega());
  }

  @Test
  @DisplayName("CardDTO: equals and hashCode")
  void cardDTO_equalsAndHashCode() {
    CardDTO dto1 = CardDTO.builder()
            .id(CARD_ID)
            .name("Pikachu")
            .supertype(CardSupertype.POKEMON)
            .build();

    CardDTO dto2 = CardDTO.builder()
            .id(CARD_ID)
            .name("Pikachu")
            .supertype(CardSupertype.POKEMON)
            .build();

    assertEquals(dto1, dto2);
    assertEquals(dto1.hashCode(), dto2.hashCode());
  }

  @Test
  @DisplayName("CardDTO: no-args constructor")
  void cardDTO_noArgsConstructor() {
    CardDTO dto = new CardDTO();
    assertNull(dto.getId());
    assertNull(dto.getName());
  }
}
