package ar.edu.utn.frc.tup.piii.mappers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.entities.Ability;
import ar.edu.utn.frc.tup.piii.entities.Attack;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CardDtoMapperTest {

  private static final UUID CARD_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @InjectMocks
  private CardDtoMapper mapper;

  @Test
  @DisplayName("toDTO maps PokemonCard including attacks and abilities")
  void toDTO_mapsPokemonCard() {
    // GIVEN
    PokemonCard pokemon = new PokemonCard(
        60,
        PokemonStage.BASIC,
        EnergyType.WATER,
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
    pokemon.setId(CARD_ID);
    pokemon.setApiId("p-1");
    pokemon.setName("Pikachu");
    pokemon.setSetCode("xy1");
    pokemon.setSetName("XY");
    pokemon.setSupertype(CardSupertype.POKEMON);
    pokemon.setSubtypes(List.of("Basic"));
    pokemon.getAttacks().add(new Attack("Thunderbolt", 100, "Damage", pokemon));
    pokemon.getAbilities().add(new Ability("Static", "Poké-Body", "Text", pokemon));

    // WHEN
    CardDTO dto = mapper.toDTO(pokemon);

    // THEN
    assertEquals(CARD_ID, dto.getId());
    assertEquals("Pikachu", dto.getName());
    assertEquals(CardSupertype.POKEMON, dto.getSupertype());
    assertEquals(60, dto.getHp());
    assertEquals(EnergyType.WATER, dto.getPokemonType());
    assertEquals("Fire", dto.getWeakness());
    assertEquals(2, dto.getWeaknessMult());
    assertEquals("Water", dto.getResistance());
    assertEquals(-20, dto.getResistanceValue());
    assertEquals(1, dto.getAttacks().size());
    assertEquals(1, dto.getAbilities().size());
  }

  @Test
  @DisplayName("toDTO maps EnergyCard")
  void toDTO_mapsEnergyCard() {
    // GIVEN
    EnergyCard energy = new EnergyCard(EnergyType.LIGHTNING, true);
    energy.setId(CARD_ID);
    energy.setApiId("e-1");
    energy.setName("Lightning Energy");
    energy.setSetCode("xy1");
    energy.setSetName("XY");
    energy.setSupertype(CardSupertype.ENERGY);
    energy.setSubtypes(new ArrayList<>());

    // WHEN
    CardDTO dto = mapper.toDTO(energy);

    // THEN
    assertEquals(CARD_ID, dto.getId());
    assertEquals(CardSupertype.ENERGY, dto.getSupertype());
    assertEquals(EnergyType.LIGHTNING, dto.getEnergyType());
    assertTrue(dto.getIsBasic());
  }

  @Test
  @DisplayName("toDTO maps TrainerCard")
  void toDTO_mapsTrainerCard() {
    // GIVEN
    TrainerCard trainer = new TrainerCard(TrainerSubtype.ITEM, "Heal 20 damage");
    trainer.setId(CARD_ID);
    trainer.setApiId("t-1");
    trainer.setName("Potion");
    trainer.setSetCode("xy1");
    trainer.setSetName("XY");
    trainer.setSupertype(CardSupertype.TRAINER);
    trainer.setSubtypes(List.of("Item"));

    // WHEN
    CardDTO dto = mapper.toDTO(trainer);

    // THEN
    assertEquals(CARD_ID, dto.getId());
    assertEquals(CardSupertype.TRAINER, dto.getSupertype());
    assertEquals(TrainerSubtype.ITEM, dto.getTrainerSubtype());
    assertEquals("Heal 20 damage", dto.getEffectText());
  }

  @Test
  @DisplayName("toDTO throws IllegalArgumentException when card is null")
  void toDTO_throwsIllegalArgumentException_whenCardIsNull() {
    // WHEN & THEN
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
        mapper.toDTO(null)
    );
    assertEquals("Card cannot be null", exception.getMessage());
  }

  @Test
  @DisplayName("toDTO throws IllegalArgumentException for unknown card subclass")
  void toDTO_throwsIllegalArgumentException_forUnknownCardSubclass() {
    // GIVEN
    Card unknownCard = new Card() {};

    // WHEN & THEN
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
        mapper.toDTO(unknownCard)
    );
    assertTrue(exception.getMessage().contains("Unknown card type:"));
  }

  @Test
  @DisplayName("toDTOList returns empty list for null input")
  void toDTOList_returnsEmptyList_whenNull() {
    // WHEN
    List<CardDTO> result = mapper.toDTOList(null);

    // THEN
    assertNotNull(result);
    assertTrue(result.isEmpty());
  }

  @Test
  @DisplayName("toDTOList maps list of cards successfully")
  void toDTOList_mapsListSuccessfully() {
    // GIVEN
    PokemonCard pokemon = new PokemonCard();
    pokemon.setId(CARD_ID);
    pokemon.setApiId("p-1");
    pokemon.setName("Pikachu");
    pokemon.setSupertype(CardSupertype.POKEMON);
    pokemon.setSetCode("xy1");
    pokemon.setSetName("XY");

    TrainerCard trainer = new TrainerCard(TrainerSubtype.ITEM, "Heal 20 damage");
    trainer.setId(CARD_ID);
    trainer.setApiId("t-1");
    trainer.setName("Potion");
    trainer.setSupertype(CardSupertype.TRAINER);
    trainer.setSetCode("xy1");
    trainer.setSetName("XY");

    List<Card> cards = List.of(pokemon, trainer);

    // WHEN
    List<CardDTO> result = mapper.toDTOList(cards);

    // THEN
    assertNotNull(result);
    assertEquals(2, result.size());
    assertEquals("Pikachu", result.get(0).getName());
    assertEquals("Potion", result.get(1).getName());
  }

  @Test
  @DisplayName("Reflection: toTrainerCardDTO maps private trainer mapping method")
  void test_private_toTrainerCardDTO_with_reflection() throws Exception {
    // GIVEN
    TrainerCard trainer = new TrainerCard(TrainerSubtype.ITEM, "Heal 20 damage");
    trainer.setId(CARD_ID);
    trainer.setApiId("t-1");
    trainer.setName("Potion");
    trainer.setSetCode("xy1");
    trainer.setSetName("XY");
    trainer.setSupertype(CardSupertype.TRAINER);
    trainer.setSubtypes(List.of("Item"));

    // WHEN
    Method method = CardDtoMapper.class.getDeclaredMethod("toTrainerCardDTO", TrainerCard.class);
    method.setAccessible(true);
    CardDTO dto = (CardDTO) method.invoke(mapper, trainer);

    // THEN
    assertNotNull(dto);
    assertEquals(CARD_ID, dto.getId());
    assertEquals(CardSupertype.TRAINER, dto.getSupertype());
    assertEquals(TrainerSubtype.ITEM, dto.getTrainerSubtype());
    assertEquals("Heal 20 damage", dto.getEffectText());
  }

  @Test
  @DisplayName("Reflection: toEnergyCardDTO maps private energy mapping method")
  void test_private_toEnergyCardDTO_with_reflection() throws Exception {
    // GIVEN
    EnergyCard energy = new EnergyCard(EnergyType.LIGHTNING, true);
    energy.setId(CARD_ID);
    energy.setApiId("e-1");
    energy.setName("Lightning Energy");
    energy.setSetCode("xy1");
    energy.setSetName("XY");
    energy.setSupertype(CardSupertype.ENERGY);
    energy.setSubtypes(new ArrayList<>());

    // WHEN
    Method method = CardDtoMapper.class.getDeclaredMethod("toEnergyCardDTO", EnergyCard.class);
    method.setAccessible(true);
    CardDTO dto = (CardDTO) method.invoke(mapper, energy);

    // THEN
    assertNotNull(dto);
    assertEquals(CARD_ID, dto.getId());
    assertEquals(CardSupertype.ENERGY, dto.getSupertype());
    assertEquals(EnergyType.LIGHTNING, dto.getEnergyType());
    assertTrue(dto.getIsBasic());
  }

  @Test
  @DisplayName("Reflection: toPokemonCardDTO maps private Pokemon mapping method")
  void test_private_toPokemonCardDTO_with_reflection() throws Exception {
    // GIVEN
    PokemonCard pokemon = new PokemonCard(
        60,
        PokemonStage.BASIC,
        EnergyType.WATER,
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
    pokemon.setId(CARD_ID);
    pokemon.setApiId("p-1");
    pokemon.setName("Pikachu");
    pokemon.setSetCode("xy1");
    pokemon.setSetName("XY");
    pokemon.setSupertype(CardSupertype.POKEMON);
    pokemon.setSubtypes(List.of("Basic"));

    // WHEN
    Method method = CardDtoMapper.class.getDeclaredMethod("toPokemonCardDTO", PokemonCard.class);
    method.setAccessible(true);
    CardDTO dto = (CardDTO) method.invoke(mapper, pokemon);

    // THEN
    assertNotNull(dto);
    assertEquals(CARD_ID, dto.getId());
    assertEquals("Pikachu", dto.getName());
    assertEquals(CardSupertype.POKEMON, dto.getSupertype());
    assertEquals(60, dto.getHp());
    assertEquals(EnergyType.WATER, dto.getPokemonType());
    assertEquals("Fire", dto.getWeakness());
    assertEquals(2, dto.getWeaknessMult());
    assertEquals("Water", dto.getResistance());
    assertEquals(-20, dto.getResistanceValue());
  }
}
