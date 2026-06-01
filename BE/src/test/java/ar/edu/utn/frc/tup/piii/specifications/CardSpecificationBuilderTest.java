package ar.edu.utn.frc.tup.piii.specifications;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CardSpecificationBuilderTest {

    @Test
    @DisplayName("fromRequest: returns null when request is null")
    void fromRequest_should_returnNull_when_requestIsNull() {
        Specification<Card> spec = CardSpecificationBuilder.fromRequest(null);
        assertNull(spec);
    }

    @Test
    @DisplayName("fromRequest: returns null when request has no parameters set")
    void fromRequest_should_returnNull_when_requestIsEmpty() {
        CardSearchRequest request = new CardSearchRequest();
        Specification<Card> spec = CardSpecificationBuilder.fromRequest(request);
        assertNull(spec);
    }

    @Test
    @DisplayName("fromRequest: returns null when string filters are blank")
    void fromRequest_should_returnNull_when_stringFiltersAreBlank() {
        CardSearchRequest request = CardSearchRequest.builder()
                .setCode("   ")
                .name("")
                .build();
        Specification<Card> spec = CardSpecificationBuilder.fromRequest(request);
        assertNull(spec);
    }

    @Test
    @DisplayName("fromRequest: constructs simple Specification when only setCode is provided")
    void fromRequest_should_constructSpec_when_onlySetCodeProvided() {
        CardSearchRequest request = CardSearchRequest.builder()
                .setCode("xy1")
                .build();
        Specification<Card> spec = CardSpecificationBuilder.fromRequest(request);
        assertNotNull(spec);
    }

    @Test
    @DisplayName("fromRequest: constructs simple Specification when only name is provided")
    void fromRequest_should_constructSpec_when_onlyNameProvided() {
        CardSearchRequest request = CardSearchRequest.builder()
                .name("Charizard")
                .build();
        Specification<Card> spec = CardSpecificationBuilder.fromRequest(request);
        assertNotNull(spec);
    }

    @Test
    @DisplayName("fromRequest: constructs combined Specification when multiple filters are active")
    void fromRequest_should_constructCombinedSpec_when_multipleFiltersActive() {
        CardSearchRequest request = CardSearchRequest.builder()
                .setCode("xy1")
                .name("Pikachu")
                .supertype(CardSupertype.POKEMON)
                .energyType(EnergyType.LIGHTNING)
                .stage(PokemonStage.BASIC)
                .build();

        Specification<Card> spec = CardSpecificationBuilder.fromRequest(request);
        assertNotNull(spec);
    }
}
