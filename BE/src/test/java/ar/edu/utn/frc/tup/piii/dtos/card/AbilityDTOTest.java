package ar.edu.utn.frc.tup.piii.dtos.card;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AbilityDTOTest {

  @Test
  @DisplayName("AbilityDTO: creates with all fields")
  void abilityDTO_allFields() {
    AbilityDTO dto = AbilityDTO.builder()
            .id(1L)
            .name("Static")
            .abilityType("Poké-Body")
            .effectText("Prevents attacks from the opponent's Pokémon")
            .build();

    assertEquals(1L, dto.getId());
    assertEquals("Static", dto.getName());
    assertEquals("Poké-Body", dto.getAbilityType());
    assertEquals("Prevents attacks from the opponent's Pokémon", dto.getEffectText());
  }

  @Test
  @DisplayName("AbilityDTO: Poké-Power type")
  void abilityDTO_pokePowerType() {
    AbilityDTO dto = AbilityDTO.builder()
            .id(2L)
            .name("Call for Family")
            .abilityType("Poké-Power")
            .effectText("Once during your turn")
            .build();

    assertEquals("Poké-Power", dto.getAbilityType());
  }

  @Test
  @DisplayName("AbilityDTO: Ability type")
  void abilityDTO_abilityType() {
    AbilityDTO dto = AbilityDTO.builder()
            .id(3L)
            .name("Intimidating Mane")
            .abilityType("Ability")
            .effectText("Reduces opponent's damage")
            .build();

    assertEquals("Ability", dto.getAbilityType());
  }

  @Test
  @DisplayName("AbilityDTO: no-args constructor")
  void abilityDTO_noArgsConstructor() {
    AbilityDTO dto = new AbilityDTO();
    assertNull(dto.getId());
    assertNull(dto.getName());
  }

  @Test
  @DisplayName("AbilityDTO: all-args constructor")
  void abilityDTO_allArgsConstructor() {
    AbilityDTO dto = new AbilityDTO(1L, "Static", "Poké-Body", "Prevents attacks");

    assertEquals(1L, dto.getId());
    assertEquals("Static", dto.getName());
    assertEquals("Poké-Body", dto.getAbilityType());
    assertEquals("Prevents attacks", dto.getEffectText());
  }

  @Test
  @DisplayName("AbilityDTO: equals and hashCode")
  void abilityDTO_equalsAndHashCode() {
    AbilityDTO dto1 = new AbilityDTO(1L, "Static", "Poké-Body", "Prevents attacks");
    AbilityDTO dto2 = new AbilityDTO(1L, "Static", "Poké-Body", "Prevents attacks");

    assertEquals(dto1, dto2);
    assertEquals(dto1.hashCode(), dto2.hashCode());
  }

  @Test
  @DisplayName("AbilityDTO: different IDs means not equal")
  void abilityDTO_differentIds_notEqual() {
    AbilityDTO dto1 = new AbilityDTO(1L, "Static", "Poké-Body", "Prevents attacks");
    AbilityDTO dto2 = new AbilityDTO(2L, "Static", "Poké-Body", "Prevents attacks");

    assertNotEquals(dto1, dto2);
  }

  @Test
  @DisplayName("AbilityDTO: with null effect text")
  void abilityDTO_nullEffectText() {
    AbilityDTO dto = AbilityDTO.builder()
            .id(4L)
            .name("SomeAbility")
            .abilityType("Ability")
            .effectText(null)
            .build();

    assertNull(dto.getEffectText());
  }
}
