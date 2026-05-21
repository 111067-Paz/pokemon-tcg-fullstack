package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttackDTOTest {

  @Test
  @DisplayName("AttackDTO: creates with all fields")
  void attackDTO_allFields() {
    AttackDTO dto = AttackDTO.builder()
            .id(1L)
            .name("Thunderbolt")
            .baseDamage(100)
            .energyCost(List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING, EnergyType.COLORLESS))
            .effectText("Does 100 damage to the opponent's Active Pokémon")
            .build();

    assertEquals(1L, dto.getId());
    assertEquals("Thunderbolt", dto.getName());
    assertEquals(100, dto.getBaseDamage());
    assertEquals(3, dto.getEnergyCost().size());
    assertEquals("Does 100 damage to the opponent's Active Pokémon", dto.getEffectText());
  }

  @Test
  @DisplayName("AttackDTO: zero base damage")
  void attackDTO_zeroDamage() {
    AttackDTO dto = AttackDTO.builder()
            .id(2L)
            .name("Growl")
            .baseDamage(0)
            .energyCost(List.of(EnergyType.COLORLESS))
            .effectText("The opponent's Active Pokémon's attack costs 2 more")
            .build();

    assertEquals(0, dto.getBaseDamage());
  }

  @Test
  @DisplayName("AttackDTO: high base damage")
  void attackDTO_highDamage() {
    AttackDTO dto = AttackDTO.builder()
            .id(3L)
            .name("Giga Impact")
            .baseDamage(250)
            .energyCost(List.of(
                    EnergyType.COLORLESS, EnergyType.COLORLESS, EnergyType.COLORLESS,
                    EnergyType.COLORLESS, EnergyType.COLORLESS
            ))
            .effectText("High damage attack")
            .build();

    assertEquals(250, dto.getBaseDamage());
  }

  @Test
  @DisplayName("AttackDTO: no-args constructor")
  void attackDTO_noArgsConstructor() {
    AttackDTO dto = new AttackDTO();
    assertNull(dto.getId());
    assertNull(dto.getName());
  }

  @Test
  @DisplayName("AttackDTO: all-args constructor")
  void attackDTO_allArgsConstructor() {
    List<EnergyType> costs = List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING);
    AttackDTO dto = new AttackDTO(1L, "Pikachu Bolt", 90, costs, "90 damage to opponent");

    assertEquals(1L, dto.getId());
    assertEquals("Pikachu Bolt", dto.getName());
    assertEquals(90, dto.getBaseDamage());
    assertEquals(2, dto.getEnergyCost().size());
    assertEquals("90 damage to opponent", dto.getEffectText());
  }

  @Test
  @DisplayName("AttackDTO: equals and hashCode")
  void attackDTO_equalsAndHashCode() {
    List<EnergyType> costs = List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING, EnergyType.COLORLESS);
    AttackDTO dto1 = new AttackDTO(1L, "Thunderbolt", 100, costs, "100 damage");
    AttackDTO dto2 = new AttackDTO(1L, "Thunderbolt", 100, costs, "100 damage");

    assertEquals(dto1, dto2);
    assertEquals(dto1.hashCode(), dto2.hashCode());
  }

  @Test
  @DisplayName("AttackDTO: different IDs means not equal")
  void attackDTO_differentIds_notEqual() {
    List<EnergyType> costs = List.of(EnergyType.LIGHTNING, EnergyType.LIGHTNING, EnergyType.COLORLESS);
    AttackDTO dto1 = new AttackDTO(1L, "Thunderbolt", 100, costs, "100 damage");
    AttackDTO dto2 = new AttackDTO(2L, "Thunderbolt", 100, costs, "100 damage");

    assertNotEquals(dto1, dto2);
  }

  @Test
  @DisplayName("AttackDTO: empty energy cost")
  void attackDTO_emptyEnergyCost() {
    AttackDTO dto = AttackDTO.builder()
            .id(4L)
            .name("Free Attack")
            .baseDamage(10)
            .energyCost(List.of())
            .effectText("No energy required")
            .build();

    assertTrue(dto.getEnergyCost().isEmpty());
  }

  @Test
  @DisplayName("AttackDTO: null energy cost")
  void attackDTO_nullEnergyCost() {
    AttackDTO dto = AttackDTO.builder()
            .id(5L)
            .name("Test Attack")
            .baseDamage(50)
            .energyCost(null)
            .effectText("Test effect")
            .build();

    assertNull(dto.getEnergyCost());
  }
}
