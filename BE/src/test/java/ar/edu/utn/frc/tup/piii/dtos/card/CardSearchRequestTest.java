package ar.edu.utn.frc.tup.piii.dtos.card;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CardSearchRequestTest {

  @Test
  @DisplayName("CardSearchRequest: builder with all fields")
  void cardSearchRequest_builderAllFields() {
    CardSearchRequest request = CardSearchRequest.builder()
            .setCode("xy1")
            .name("Pikachu")
            .supertype(CardSupertype.POKEMON)
            .energyType(EnergyType.LIGHTNING)
            .build();

    assertEquals("xy1", request.getSetCode());
    assertEquals("Pikachu", request.getName());
    assertEquals(CardSupertype.POKEMON, request.getSupertype());
    assertEquals(EnergyType.LIGHTNING, request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: builder with only setCode")
  void cardSearchRequest_onlySetCode() {
    CardSearchRequest request = CardSearchRequest.builder()
            .setCode("xy1")
            .build();

    assertEquals("xy1", request.getSetCode());
    assertNull(request.getName());
    assertNull(request.getSupertype());
    assertNull(request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: builder with only name")
  void cardSearchRequest_onlyName() {
    CardSearchRequest request = CardSearchRequest.builder()
            .name("Pikachu")
            .build();

    assertNull(request.getSetCode());
    assertEquals("Pikachu", request.getName());
    assertNull(request.getSupertype());
    assertNull(request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: builder with only supertype")
  void cardSearchRequest_onlySupertype() {
    CardSearchRequest request = CardSearchRequest.builder()
            .supertype(CardSupertype.ENERGY)
            .build();

    assertNull(request.getSetCode());
    assertNull(request.getName());
    assertEquals(CardSupertype.ENERGY, request.getSupertype());
    assertNull(request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: builder with only energyType")
  void cardSearchRequest_onlyEnergyType() {
    CardSearchRequest request = CardSearchRequest.builder()
            .energyType(EnergyType.FIRE)
            .build();

    assertNull(request.getSetCode());
    assertNull(request.getName());
    assertNull(request.getSupertype());
    assertEquals(EnergyType.FIRE, request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: no-args constructor")
  void cardSearchRequest_noArgsConstructor() {
    CardSearchRequest request = new CardSearchRequest();

    assertNull(request.getSetCode());
    assertNull(request.getName());
    assertNull(request.getSupertype());
    assertNull(request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: all-args constructor")
  void cardSearchRequest_allArgsConstructor() {
    CardSearchRequest request = new CardSearchRequest("xy1", "Pikachu", CardSupertype.POKEMON, EnergyType.LIGHTNING);

    assertEquals("xy1", request.getSetCode());
    assertEquals("Pikachu", request.getName());
    assertEquals(CardSupertype.POKEMON, request.getSupertype());
    assertEquals(EnergyType.LIGHTNING, request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: setters work")
  void cardSearchRequest_setters() {
    CardSearchRequest request = new CardSearchRequest();

    request.setSetCode("xy2");
    request.setName("Charizard");
    request.setSupertype(CardSupertype.TRAINER);
    request.setEnergyType(EnergyType.WATER);

    assertEquals("xy2", request.getSetCode());
    assertEquals("Charizard", request.getName());
    assertEquals(CardSupertype.TRAINER, request.getSupertype());
    assertEquals(EnergyType.WATER, request.getEnergyType());
  }

  @Test
  @DisplayName("CardSearchRequest: equals and hashCode")
  void cardSearchRequest_equalsAndHashCode() {
    CardSearchRequest request1 = new CardSearchRequest("xy1", "Pikachu", CardSupertype.POKEMON, null);
    CardSearchRequest request2 = new CardSearchRequest("xy1", "Pikachu", CardSupertype.POKEMON, null);

    assertEquals(request1, request2);
    assertEquals(request1.hashCode(), request2.hashCode());
  }

  @Test
  @DisplayName("CardSearchRequest: mixed filter combination")
  void cardSearchRequest_mixedFilters() {
    CardSearchRequest request = CardSearchRequest.builder()
            .setCode("xy1")
            .supertype(CardSupertype.ENERGY)
            .energyType(EnergyType.LIGHTNING)
            .build();

    assertEquals("xy1", request.getSetCode());
    assertNull(request.getName());
    assertEquals(CardSupertype.ENERGY, request.getSupertype());
    assertEquals(EnergyType.LIGHTNING, request.getEnergyType());
  }
}
