package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class AttackAbilityTest {

  @Test
  @DisplayName("Attack: convenience constructor initializes energyCost")
  void attack_constructor_initializesEnergyCost() {
    // GIVEN
    PokemonCard pokemonCard = new PokemonCard();
    pokemonCard.setApiId("p-1");
    pokemonCard.setName("Pikachu");
    pokemonCard.setSetCode("xy1");
    pokemonCard.setSupertype(CardSupertype.POKEMON);
    pokemonCard.setStage(PokemonStage.BASIC);
    pokemonCard.setAttacks(new ArrayList<>());
    pokemonCard.setAbilities(new ArrayList<>());

    // WHEN
    Attack attack = new Attack("Thunderbolt", 100, "Deal 100 damage", pokemonCard);

    // THEN
    assertEquals("Thunderbolt", attack.getName());
    assertEquals(100, attack.getBaseDamage());
    assertEquals("Deal 100 damage", attack.getEffectText());
    assertEquals(pokemonCard, attack.getPokemonCard());
    assertNotNull(attack.getEnergyCost());
    assertTrue(attack.getEnergyCost().isEmpty());
  }

  @Test
  @DisplayName("Attack: getters and setters map fields")
  void attack_gettersSetters() {
    // GIVEN
    PokemonCard pokemonCard = new PokemonCard();
    List<EnergyType> energyCost = List.of(EnergyType.LIGHTNING, EnergyType.COLORLESS);

    // WHEN
    Attack attack = new Attack();
    attack.setId(1L);
    attack.setName("Electro Ball");
    attack.setBaseDamage(50);
    attack.setEffectText("Basic damage");
    attack.setEnergyCost(energyCost);
    attack.setPokemonCard(pokemonCard);

    // THEN
    assertEquals(1L, attack.getId());
    assertEquals("Electro Ball", attack.getName());
    assertEquals(50, attack.getBaseDamage());
    assertEquals("Basic damage", attack.getEffectText());
    assertEquals(energyCost, attack.getEnergyCost());
    assertEquals(pokemonCard, attack.getPokemonCard());
  }

  @Test
  @DisplayName("Ability: convenience constructor sets fields")
  void ability_constructor_setsFields() {
    // GIVEN
    PokemonCard pokemonCard = new PokemonCard();

    // WHEN
    Ability ability = new Ability("Static", "Poké-Body", "Prevents attacks", pokemonCard);

    // THEN
    assertEquals("Static", ability.getName());
    assertEquals("Poké-Body", ability.getAbilityType());
    assertEquals("Prevents attacks", ability.getEffectText());
    assertEquals(pokemonCard, ability.getPokemonCard());
  }

  @Test
  @DisplayName("Ability: getters and setters map fields")
  void ability_gettersSetters() {
    // GIVEN
    PokemonCard pokemonCard = new PokemonCard();

    // WHEN
    Ability ability = new Ability();
    ability.setId(1L);
    ability.setName("Static");
    ability.setAbilityType("Poké-Body");
    ability.setEffectText("Prevents attacks");
    ability.setPokemonCard(pokemonCard);

    // THEN
    assertEquals(1L, ability.getId());
    assertEquals("Static", ability.getName());
    assertEquals("Poké-Body", ability.getAbilityType());
    assertEquals("Prevents attacks", ability.getEffectText());
    assertEquals(pokemonCard, ability.getPokemonCard());
  }
}
