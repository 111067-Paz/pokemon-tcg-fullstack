package ar.edu.utn.frc.tup.piii.external;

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
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CardMapperTest {

  @InjectMocks
  private CardMapper mapper;

  @Test
  @DisplayName("toEntity: maps PokemonCard correctly via public interface")
  void toEntity_mapsPokemonCard_correctly() {
    PokemonTcgCardResponse pokemon = PokemonTcgCardResponse.builder()
        .id("p-1")
        .name("Pikachu")
        .supertype("Pokémon")
        .subtypes(List.of("Basic"))
        .hp("60")
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .images(new PokemonTcgCardResponse.ImageResponse("small", "large"))
        .attacks(Collections.emptyList())
        .abilities(Collections.emptyList())
        .weaknesses(Collections.emptyList())
        .resistances(Collections.emptyList())
        .retreatCost(Collections.emptyList())
        .build();

    Card c = mapper.toEntity(pokemon);
    assertNotNull(c);
    assertTrue(c instanceof PokemonCard);
  }

  @Test
  @DisplayName("toEntity: maps EnergyCard correctly via public interface")
  void toEntity_mapsEnergyCard_correctly() {
    PokemonTcgCardResponse energy = PokemonTcgCardResponse.builder()
        .id("e-1")
        .name("Energy")
        .supertype("Energy")
        .subtypes(Collections.emptyList())
        .images(new PokemonTcgCardResponse.ImageResponse("s", "l"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .build();

    Card c = mapper.toEntity(energy);
    assertNotNull(c);
    assertTrue(c instanceof EnergyCard);
  }

  @Test
  @DisplayName("toEntity: maps TrainerCard correctly via public interface")
  void toEntity_mapsTrainerCard_correctly() {
    PokemonTcgCardResponse trainer = PokemonTcgCardResponse.builder()
        .id("t-1")
        .name("Item Card")
        .supertype("Trainer")
        .subtypes(List.of("Item"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .images(new PokemonTcgCardResponse.ImageResponse("s", "l"))
        .abilities(Collections.emptyList())
        .attacks(Collections.emptyList())
        .weaknesses(Collections.emptyList())
        .resistances(Collections.emptyList())
        .retreatCost(Collections.emptyList())
        .build();

    Card c = mapper.toEntity(trainer);
    assertNotNull(c);
    assertTrue(c instanceof TrainerCard);
  }

  @Test
  @DisplayName("toEntity: throws IllegalArgumentException when unknown supertype")
  void toEntity_throwsException_whenUnknownSupertype() {
    PokemonTcgCardResponse unknown = PokemonTcgCardResponse.builder()
        .id("u-1")
        .name("Unknown Card")
        .supertype("Secret")
        .build();

    assertThrows(IllegalArgumentException.class, () -> mapper.toEntity(unknown));
  }

  @Test
  @DisplayName("toEntity: returns null when response is null")
  void toEntity_returnsNull_whenResponseIsNull() {
    assertNull(mapper.toEntity(null));
  }

  // --- REFLECTION TESTS FOR PRIVATE HELPER METHODS ---

  @Test
  @DisplayName("Reflection: parseDamage correctly parses integers and modifiers")
  void test_private_parseDamage_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseDamage", String.class);
    method.setAccessible(true);

    assertEquals(30, method.invoke(mapper, "30"));
    assertEquals(30, method.invoke(mapper, "30+"));
    assertEquals(50, method.invoke(mapper, "50x"));
    assertEquals(100, method.invoke(mapper, "100-"));
    assertEquals(0, method.invoke(mapper, ""));
    assertEquals(0, method.invoke(mapper, "   "));
    assertEquals(0, method.invoke(mapper, (String) null));
    assertEquals(0, method.invoke(mapper, "no-damage"));
  }

  @Test
  @DisplayName("Reflection: parseRetreatCost returns size of list or null")
  void test_private_parseRetreatCost_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseRetreatCost", List.class);
    method.setAccessible(true);

    assertEquals(2, method.invoke(mapper, List.of("Colorless", "Colorless")));
    assertEquals(1, method.invoke(mapper, List.of("Colorless")));
    assertNull(method.invoke(mapper, Collections.emptyList()));
    assertNull(method.invoke(mapper, (List<String>) null));
  }

  @Test
  @DisplayName("Reflection: parseEnergyCost converts list of codes to EnergyTypes")
  @SuppressWarnings("unchecked")
  void test_private_parseEnergyCost_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseEnergyCost", List.class);
    method.setAccessible(true);

    List<EnergyType> result = (List<EnergyType>) method.invoke(mapper, List.of("R", "C", "INVALID", "W"));
    assertNotNull(result);
    assertEquals(3, result.size());
    assertEquals(EnergyType.FIRE, result.get(0));
    assertEquals(EnergyType.COLORLESS, result.get(1));
    assertEquals(EnergyType.WATER, result.get(2));

    List<EnergyType> nullResult = (List<EnergyType>) method.invoke(mapper, (List<String>) null);
    assertNotNull(nullResult);
    assertTrue(nullResult.isEmpty());
  }

  @Test
  @DisplayName("Reflection: parseStage determines Pokemon stage correctly")
  void test_private_parseStage_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseStage", List.class, String.class);
    method.setAccessible(true);

    assertEquals(PokemonStage.BASIC, method.invoke(mapper, List.of("Basic"), null));
    assertEquals(PokemonStage.STAGE_1, method.invoke(mapper, List.of("Stage 1"), "Charmander"));
    assertEquals(PokemonStage.STAGE_2, method.invoke(mapper, List.of("Stage 2"), "Charmeleon"));
    assertEquals(PokemonStage.BASIC, method.invoke(mapper, Collections.emptyList(), null));
    assertEquals(PokemonStage.BASIC, method.invoke(mapper, (List<String>) null, null));
    assertEquals(PokemonStage.MEGA, method.invoke(mapper, List.of("Mega"), null));
    assertEquals(PokemonStage.MEGA, method.invoke(mapper, List.of("EX"), "Charizard"));
    assertEquals(PokemonStage.BASIC, method.invoke(mapper, List.of("EX"), null));
    assertEquals(PokemonStage.BASIC, method.invoke(mapper, List.of("EX"), ""));
    assertEquals(PokemonStage.STAGE_1, method.invoke(mapper, List.of("SomeOtherSubtype"), "Charmeleon"));
  }

  @Test
  @DisplayName("Reflection: parseEnergyType detects types from card name")
  void test_private_parseEnergyType_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseEnergyType", PokemonTcgCardResponse.class);
    method.setAccessible(true);

    PokemonTcgCardResponse rFire = PokemonTcgCardResponse.builder().name("Fire Energy").build();
    PokemonTcgCardResponse rWater = PokemonTcgCardResponse.builder().name("Water Energy").build();
    PokemonTcgCardResponse rGrass = PokemonTcgCardResponse.builder().name("Grass Energy").build();
    PokemonTcgCardResponse rLightning = PokemonTcgCardResponse.builder().name("Lightning Energy").build();
    PokemonTcgCardResponse rPsychic = PokemonTcgCardResponse.builder().name("Psychic Energy").build();
    PokemonTcgCardResponse rFighting = PokemonTcgCardResponse.builder().name("Fighting Energy").build();
    PokemonTcgCardResponse rDarkness = PokemonTcgCardResponse.builder().name("Darkness Energy").build();
    PokemonTcgCardResponse rMetal = PokemonTcgCardResponse.builder().name("Metal Energy").build();
    PokemonTcgCardResponse rFairy = PokemonTcgCardResponse.builder().name("Fairy Energy").build();
    PokemonTcgCardResponse rDragon = PokemonTcgCardResponse.builder().name("Dragon Energy").build();
    PokemonTcgCardResponse rColorless = PokemonTcgCardResponse.builder().name("Double Colorless").build();

    assertEquals(EnergyType.FIRE, method.invoke(mapper, rFire));
    assertEquals(EnergyType.WATER, method.invoke(mapper, rWater));
    assertEquals(EnergyType.GRASS, method.invoke(mapper, rGrass));
    assertEquals(EnergyType.LIGHTNING, method.invoke(mapper, rLightning));
    assertEquals(EnergyType.PSYCHIC, method.invoke(mapper, rPsychic));
    assertEquals(EnergyType.FIGHTING, method.invoke(mapper, rFighting));
    assertEquals(EnergyType.DARKNESS, method.invoke(mapper, rDarkness));
    assertEquals(EnergyType.METAL, method.invoke(mapper, rMetal));
    assertEquals(EnergyType.FAIRY, method.invoke(mapper, rFairy));
    assertEquals(EnergyType.DRAGON, method.invoke(mapper, rDragon));
    assertEquals(EnergyType.COLORLESS, method.invoke(mapper, rColorless));
  }

  @Test
  @DisplayName("Reflection: parseEnergyTypeFromCode maps single letter to EnergyType")
  void test_private_parseEnergyTypeFromCode_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseEnergyTypeFromCode", String.class);
    method.setAccessible(true);

    assertEquals(EnergyType.FIRE, method.invoke(mapper, "R"));
    assertEquals(EnergyType.WATER, method.invoke(mapper, "W"));
    assertEquals(EnergyType.GRASS, method.invoke(mapper, "G"));
    assertEquals(EnergyType.LIGHTNING, method.invoke(mapper, "L"));
    assertEquals(EnergyType.PSYCHIC, method.invoke(mapper, "P"));
    assertEquals(EnergyType.FIGHTING, method.invoke(mapper, "F"));
    assertEquals(EnergyType.DARKNESS, method.invoke(mapper, "D"));
    assertEquals(EnergyType.METAL, method.invoke(mapper, "M"));
    assertEquals(EnergyType.FAIRY, method.invoke(mapper, "Y"));
    assertEquals(EnergyType.DRAGON, method.invoke(mapper, "N"));
    assertEquals(EnergyType.COLORLESS, method.invoke(mapper, "C"));
    Exception exception = assertThrows(Exception.class, () -> method.invoke(mapper, "X"));
    assertTrue(exception.getCause() instanceof IllegalArgumentException);
    assertNull(method.invoke(mapper, (String) null));
  }

  @Test
  @DisplayName("Reflection: parseTrainerSubtype identifies subtypes accurately")
  void test_private_parseTrainerSubtype_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseTrainerSubtype", List.class);
    method.setAccessible(true);

    assertEquals(TrainerSubtype.ITEM, method.invoke(mapper, List.of("Item")));
    assertEquals(TrainerSubtype.SUPPORTER, method.invoke(mapper, List.of("Supporter")));
    assertEquals(TrainerSubtype.STADIUM, method.invoke(mapper, List.of("Stadium")));
    assertEquals(TrainerSubtype.POKEMON_TOOL, method.invoke(mapper, List.of("Tool")));
    assertEquals(TrainerSubtype.POKEMON_TOOL, method.invoke(mapper, List.of("Item", "Pokémon Tool")));
    assertEquals(TrainerSubtype.POKEMON_TOOL, method.invoke(mapper, List.of("Item", "Tool")));
    assertEquals(TrainerSubtype.ITEM, method.invoke(mapper, List.of("Ace Spec")));
    assertEquals(TrainerSubtype.ITEM, method.invoke(mapper, (List<String>) null));
    assertEquals(TrainerSubtype.ITEM, method.invoke(mapper, Collections.emptyList()));
  }

  @Test
  @DisplayName("Reflection: parseIntegerSafely parses strings and returns null on error")
  void test_private_parseIntegerSafely_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("parseIntegerSafely", String.class);
    method.setAccessible(true);

    assertEquals(60, method.invoke(mapper, "60"));
    assertNull(method.invoke(mapper, "abc"));
    assertNull(method.invoke(mapper, (String) null));
    assertNull(method.invoke(mapper, ""));
  }

  @Test
  @DisplayName("Reflection: toPokemonCard performs detailed parsing")
  void test_private_toPokemonCard_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("toPokemonCard", PokemonTcgCardResponse.class);
    method.setAccessible(true);

    PokemonTcgCardResponse response = PokemonTcgCardResponse.builder()
        .id("p-1")
        .name("Charizard ex")
        .supertype("Pokémon")
        .subtypes(List.of("Stage 2", "EX"))
        .types(List.of("Fire"))
        .hp("180")
        .evolvesFrom("Charmeleon")
        .retreatCost(List.of("Colorless", "Colorless", "Colorless"))
        .images(new PokemonTcgCardResponse.ImageResponse("s_url", "l_url"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .weaknesses(List.of(new PokemonTcgCardResponse.EffectResponse("Water", "x2")))
        .resistances(List.of(new PokemonTcgCardResponse.EffectResponse("Fighting", "-20")))
        .attacks(List.of(
            PokemonTcgCardResponse.AttackResponse.builder()
                .name("Slash")
                .damage("50")
                .text("Deals damage")
                .cost(List.of("C", "C"))
                .build()
        ))
        .abilities(List.of(
            PokemonTcgCardResponse.AbilityResponse.builder()
                .name("Roaring Resolve")
                .type("Ability")
                .text("Some ability text")
                .build()
        ))
        .build();

    PokemonCard pokemonCard = (PokemonCard) method.invoke(mapper, response);

    assertNotNull(pokemonCard);
    assertEquals("p-1", pokemonCard.getApiId());
    assertEquals("Charizard ex", pokemonCard.getName());
    assertEquals(CardSupertype.POKEMON, pokemonCard.getSupertype());
    assertEquals(PokemonStage.STAGE_2, pokemonCard.getStage());
    assertEquals(EnergyType.FIRE, pokemonCard.getPokemonType());
    assertTrue(pokemonCard.getIsEx());
    assertFalse(pokemonCard.getIsMega());
    assertEquals(180, pokemonCard.getHp());
    assertEquals("Charmeleon", pokemonCard.getEvolvesFrom());
    assertEquals(3, pokemonCard.getRetreatCost());
    assertEquals("Water", pokemonCard.getWeakness());
    assertEquals(2, pokemonCard.getWeaknessMult());
    assertEquals("Fighting", pokemonCard.getResistance());
    assertEquals(-20, pokemonCard.getResistanceValue());

    // Attacks
    assertEquals(1, pokemonCard.getAttacks().size());
    Attack attack = pokemonCard.getAttacks().get(0);
    assertEquals("Slash", attack.getName());
    assertEquals(50, attack.getBaseDamage());
    assertEquals(List.of(EnergyType.COLORLESS, EnergyType.COLORLESS), attack.getEnergyCost());

    // Abilities
    assertEquals(1, pokemonCard.getAbilities().size());
    Ability ability = pokemonCard.getAbilities().get(0);
    assertEquals("Roaring Resolve", ability.getName());
    assertEquals("Ability", ability.getAbilityType());
  }

  @Test
  @DisplayName("Reflection: toEnergyCard parses detailed energy information including null subtypes and fields")
  void test_private_toEnergyCard_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("toEnergyCard", PokemonTcgCardResponse.class);
    method.setAccessible(true);

    PokemonTcgCardResponse responseBasic = PokemonTcgCardResponse.builder()
        .id("e-1")
        .name("Fire Energy")
        .supertype("Energy")
        .subtypes(List.of("Basic"))
        .images(new PokemonTcgCardResponse.ImageResponse("s_url", "l_url"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .build();

    EnergyCard energyCardBasic = (EnergyCard) method.invoke(mapper, responseBasic);
    assertNotNull(energyCardBasic);
    assertEquals("e-1", energyCardBasic.getApiId());
    assertEquals("Fire Energy", energyCardBasic.getName());
    assertEquals(CardSupertype.ENERGY, energyCardBasic.getSupertype());
    assertEquals(EnergyType.FIRE, energyCardBasic.getEnergyType());
    assertTrue(energyCardBasic.getIsBasic());

    PokemonTcgCardResponse responseSpecial = PokemonTcgCardResponse.builder()
        .id("e-2")
        .name("Double Colorless Energy")
        .supertype("Energy")
        .subtypes(List.of("Special"))
        .images(new PokemonTcgCardResponse.ImageResponse("s_url", "l_url"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .build();

    EnergyCard energyCardSpecial = (EnergyCard) method.invoke(mapper, responseSpecial);
    assertNotNull(energyCardSpecial);
    assertEquals("e-2", energyCardSpecial.getApiId());
    assertEquals(EnergyType.COLORLESS, energyCardSpecial.getEnergyType());
    assertFalse(energyCardSpecial.getIsBasic());

    PokemonTcgCardResponse responseNullSubtypes = PokemonTcgCardResponse.builder()
        .id("e-3")
        .name("Fairy Energy")
        .supertype("Energy")
        .subtypes(null)
        .images(null)
        .set(null)
        .build();

    EnergyCard energyCardNull = (EnergyCard) method.invoke(mapper, responseNullSubtypes);
    assertNotNull(energyCardNull);
    assertEquals("e-3", energyCardNull.getApiId());
    assertEquals(EnergyType.FAIRY, energyCardNull.getEnergyType());
    assertTrue(energyCardNull.getIsBasic());
    assertTrue(energyCardNull.getSubtypes().isEmpty());
    assertNull(energyCardNull.getImageUrlSmall());
    assertNull(energyCardNull.getImageUrlLarge());
    assertNull(energyCardNull.getSetCode());
    assertNull(energyCardNull.getSetName());
  }

  @Test
  @DisplayName("Reflection: toTrainerCard parses detailed trainer information including null subtypes and fields")
  void test_private_toTrainerCard_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("toTrainerCard", PokemonTcgCardResponse.class);
    method.setAccessible(true);

    PokemonTcgCardResponse response = PokemonTcgCardResponse.builder()
        .id("t-1")
        .name("Professor Sycamore")
        .supertype("Trainer")
        .subtypes(List.of("Supporter"))
        .rules(List.of("Discard your hand and draw 7 cards."))
        .images(new PokemonTcgCardResponse.ImageResponse("s_url", "l_url"))
        .set(new PokemonTcgCardResponse.SetResponse("xy1", "XY1"))
        .build();

    TrainerCard trainerCard = (TrainerCard) method.invoke(mapper, response);
    assertNotNull(trainerCard);
    assertEquals("t-1", trainerCard.getApiId());
    assertEquals("Professor Sycamore", trainerCard.getName());
    assertEquals(CardSupertype.TRAINER, trainerCard.getSupertype());
    assertEquals(TrainerSubtype.SUPPORTER, trainerCard.getTrainerSubtype());
    assertEquals("Discard your hand and draw 7 cards.", trainerCard.getEffectText());

    PokemonTcgCardResponse responseNull = PokemonTcgCardResponse.builder()
        .id("t-2")
        .name("VS Seeker")
        .supertype("Trainer")
        .subtypes(null)
        .images(null)
        .set(null)
        .rules(null)
        .build();

    TrainerCard trainerCardNull = (TrainerCard) method.invoke(mapper, responseNull);
    assertNotNull(trainerCardNull);
    assertEquals("t-2", trainerCardNull.getApiId());
    assertEquals("VS Seeker", trainerCardNull.getName());
    assertEquals(CardSupertype.TRAINER, trainerCardNull.getSupertype());
    assertEquals(TrainerSubtype.ITEM, trainerCardNull.getTrainerSubtype());
    assertTrue(trainerCardNull.getSubtypes().isEmpty());
    assertNull(trainerCardNull.getImageUrlSmall());
    assertNull(trainerCardNull.getImageUrlLarge());
    assertNull(trainerCardNull.getSetCode());
    assertNull(trainerCardNull.getSetName());
    assertEquals("", trainerCardNull.getEffectText());
  }

  @Test
  @DisplayName("Reflection: toPokemonCard performs detailed parsing with null optional fields")
  void test_private_toPokemonCard_with_null_fields_with_reflection() throws Exception {
    Method method = CardMapper.class.getDeclaredMethod("toPokemonCard", PokemonTcgCardResponse.class);
    method.setAccessible(true);

    PokemonTcgCardResponse response = PokemonTcgCardResponse.builder()
        .id("p-2")
        .name("Pikachu")
        .supertype("Pokémon")
        .subtypes(null)
        .hp(null)
        .evolvesFrom(null)
        .retreatCost(null)
        .images(null)
        .set(null)
        .weaknesses(null)
        .resistances(null)
        .attacks(null)
        .abilities(null)
        .build();

    PokemonCard pokemonCard = (PokemonCard) method.invoke(mapper, response);

    assertNotNull(pokemonCard);
    assertEquals("p-2", pokemonCard.getApiId());
    assertEquals("Pikachu", pokemonCard.getName());
    assertEquals(CardSupertype.POKEMON, pokemonCard.getSupertype());
    assertEquals(PokemonStage.BASIC, pokemonCard.getStage());
    assertFalse(pokemonCard.getIsEx());
    assertFalse(pokemonCard.getIsMega());
    assertNull(pokemonCard.getHp());
    assertNull(pokemonCard.getEvolvesFrom());
    assertNull(pokemonCard.getRetreatCost());
    assertNull(pokemonCard.getWeakness());
    assertNull(pokemonCard.getWeaknessMult());
    assertNull(pokemonCard.getResistance());
    assertNull(pokemonCard.getResistanceValue());
    assertTrue(pokemonCard.getAttacks().isEmpty());
    assertTrue(pokemonCard.getAbilities().isEmpty());
  }
}

