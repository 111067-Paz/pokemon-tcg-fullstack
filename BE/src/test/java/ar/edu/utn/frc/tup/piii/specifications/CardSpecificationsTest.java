package ar.edu.utn.frc.tup.piii.specifications;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardSpecificationsTest {

    @Mock
    private Root<Card> cardRoot;

    @Mock
    private CriteriaQuery<?> criteriaQuery;

    @Mock
    private CriteriaBuilder criteriaBuilder;

    @Mock
    private Path<Object> mockPath;

    @Mock
    private Predicate mockPredicate;

    @Test
    @DisplayName("hasSetCode: constructs equal predicate on setCode path")
    void hasSetCode_should_constructEqualPredicate_when_setCodeProvided() {
        when(cardRoot.get("setCode")).thenReturn(mockPath);
        when(criteriaBuilder.equal(mockPath, "xy1")).thenReturn(mockPredicate);

        Specification<Card> specification = CardSpecifications.hasSetCode("xy1");
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(cardRoot).get("setCode");
        verify(criteriaBuilder).equal(mockPath, "xy1");
    }

    @Test
    @DisplayName("nameContains: constructs case-insensitive like predicate on lower name path")
    void nameContains_should_constructLikePredicate_when_nameProvided() {
        Expression<String> lowerNameExpression = mock(Expression.class);
        when(cardRoot.get("name")).thenReturn(mockPath);
        when(criteriaBuilder.lower(any())).thenReturn(lowerNameExpression);
        when(criteriaBuilder.like(eq(lowerNameExpression), anyString())).thenReturn(mockPredicate);

        Specification<Card> specification = CardSpecifications.nameContains("Pikachu");
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(cardRoot).get("name");
        verify(criteriaBuilder).lower(any());
        verify(criteriaBuilder).like(eq(lowerNameExpression), eq("%pikachu%"));
    }

    @Test
    @DisplayName("hasSupertype: constructs equal predicate on supertype path")
    void hasSupertype_should_constructEqualPredicate_when_supertypeProvided() {
        when(cardRoot.get("supertype")).thenReturn(mockPath);
        when(criteriaBuilder.equal(mockPath, CardSupertype.POKEMON)).thenReturn(mockPredicate);

        Specification<Card> specification = CardSpecifications.hasSupertype(CardSupertype.POKEMON);
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(cardRoot).get("supertype");
        verify(criteriaBuilder).equal(mockPath, CardSupertype.POKEMON);
    }

    @Test
    @DisplayName("hasEnergyType: constructs disjunction predicate matching EnergyCard or PokemonCard types")
    void hasEnergyType_should_constructDisjunctionPredicate_when_energyTypeProvided() {
        Expression typeExpression = mock(Expression.class);
        when(cardRoot.type()).thenReturn(typeExpression);
        when(criteriaBuilder.equal(typeExpression, EnergyCard.class)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(typeExpression, PokemonCard.class)).thenReturn(mockPredicate);

        Root<EnergyCard> treatedEnergyRoot = mock(Root.class);
        Root<PokemonCard> treatedPokemonRoot = mock(Root.class);

        when(criteriaBuilder.treat(cardRoot, EnergyCard.class)).thenReturn(treatedEnergyRoot);
        when(criteriaBuilder.treat(cardRoot, PokemonCard.class)).thenReturn(treatedPokemonRoot);

        Path<Object> energyTypePath = mock(Path.class);
        Path<Object> pokemonTypePath = mock(Path.class);

        when(treatedEnergyRoot.get("energyType")).thenReturn(energyTypePath);
        when(treatedPokemonRoot.get("pokemonType")).thenReturn(pokemonTypePath);

        when(criteriaBuilder.equal(energyTypePath, EnergyType.FIRE)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(pokemonTypePath, EnergyType.FIRE)).thenReturn(mockPredicate);

        Predicate and1 = mock(Predicate.class);
        Predicate and2 = mock(Predicate.class);
        when(criteriaBuilder.and(any(), any())).thenReturn(and1).thenReturn(and2);
        when(criteriaBuilder.or(any(), any())).thenReturn(mockPredicate);

        Specification<Card> specification = CardSpecifications.hasEnergyType(EnergyType.FIRE);
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(criteriaBuilder).treat(cardRoot, EnergyCard.class);
        verify(criteriaBuilder).treat(cardRoot, PokemonCard.class);
        verify(criteriaBuilder).or(any(), any());
    }

    @Test
    @DisplayName("hasStage: constructs evolutionary stage predicate for BASIC pokemon")
    void hasStage_should_constructStagePredicate_when_stageIsBasic() {
        Expression typeExpression = mock(Expression.class);
        when(cardRoot.type()).thenReturn(typeExpression);
        when(criteriaBuilder.equal(typeExpression, PokemonCard.class)).thenReturn(mockPredicate);

        Root<PokemonCard> treatedPokemonRoot = mock(Root.class);
        when(criteriaBuilder.treat(cardRoot, PokemonCard.class)).thenReturn(treatedPokemonRoot);

        Path<Object> stagePath = mock(Path.class);
        Path<Object> isExPath = mock(Path.class);
        Path<Object> isMegaPath = mock(Path.class);

        when(treatedPokemonRoot.get("stage")).thenReturn(stagePath);
        when(treatedPokemonRoot.get("isEx")).thenReturn(isExPath);
        when(treatedPokemonRoot.get("isMega")).thenReturn(isMegaPath);

        when(criteriaBuilder.equal(stagePath, PokemonStage.BASIC)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(isExPath, false)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(isMegaPath, false)).thenReturn(mockPredicate);

        when(criteriaBuilder.and(any(), any(), any(), any())).thenReturn(mockPredicate);

        Specification<Card> specification = CardSpecifications.hasStage(PokemonStage.BASIC);
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(criteriaBuilder).equal(typeExpression, PokemonCard.class);
        verify(treatedPokemonRoot).get("stage");
        verify(treatedPokemonRoot).get("isEx");
        verify(treatedPokemonRoot).get("isMega");
    }

    @Test
    @DisplayName("hasStage: constructs EX stage predicate excluding Mega versions")
    void hasStage_should_constructExPredicate_when_stageIsEx() {
        Expression typeExpression = mock(Expression.class);
        when(cardRoot.type()).thenReturn(typeExpression);
        when(criteriaBuilder.equal(typeExpression, PokemonCard.class)).thenReturn(mockPredicate);

        Root<PokemonCard> treatedPokemonRoot = mock(Root.class);
        when(criteriaBuilder.treat(cardRoot, PokemonCard.class)).thenReturn(treatedPokemonRoot);

        Path<Object> stagePath = mock(Path.class);
        Path<Object> isExPath = mock(Path.class);
        Path<Object> isMegaPath = mock(Path.class);

        when(treatedPokemonRoot.get("stage")).thenReturn(stagePath);
        when(treatedPokemonRoot.get("isEx")).thenReturn(isExPath);
        when(treatedPokemonRoot.get("isMega")).thenReturn(isMegaPath);

        when(criteriaBuilder.equal(stagePath, PokemonStage.EX)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(isExPath, true)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(isMegaPath, false)).thenReturn(mockPredicate);

        Predicate and1 = mock(Predicate.class);
        Predicate and2 = mock(Predicate.class);
        Predicate or1 = mock(Predicate.class);

        when(criteriaBuilder.and(any(), any())).thenReturn(and1).thenReturn(and2);
        when(criteriaBuilder.or(any(), any())).thenReturn(or1);

        Specification<Card> specification = CardSpecifications.hasStage(PokemonStage.EX);
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(treatedPokemonRoot).get("isEx");
        verify(treatedPokemonRoot).get("isMega");
    }

    @Test
    @DisplayName("hasStage: constructs MEGA stage predicate matching isMega true")
    void hasStage_should_constructMegaPredicate_when_stageIsMega() {
        Expression typeExpression = mock(Expression.class);
        when(cardRoot.type()).thenReturn(typeExpression);
        when(criteriaBuilder.equal(typeExpression, PokemonCard.class)).thenReturn(mockPredicate);

        Root<PokemonCard> treatedPokemonRoot = mock(Root.class);
        when(criteriaBuilder.treat(cardRoot, PokemonCard.class)).thenReturn(treatedPokemonRoot);

        Path<Object> stagePath = mock(Path.class);
        Path<Object> isMegaPath = mock(Path.class);

        when(treatedPokemonRoot.get("stage")).thenReturn(stagePath);
        when(treatedPokemonRoot.get("isMega")).thenReturn(isMegaPath);

        when(criteriaBuilder.equal(stagePath, PokemonStage.MEGA)).thenReturn(mockPredicate);
        when(criteriaBuilder.equal(isMegaPath, true)).thenReturn(mockPredicate);

        Predicate and1 = mock(Predicate.class);
        Predicate or1 = mock(Predicate.class);

        when(criteriaBuilder.and(any(), any())).thenReturn(and1);
        when(criteriaBuilder.or(any(), any())).thenReturn(or1);

        Specification<Card> specification = CardSpecifications.hasStage(PokemonStage.MEGA);
        Predicate result = specification.toPredicate(cardRoot, criteriaQuery, criteriaBuilder);

        assertNotNull(result);
        verify(treatedPokemonRoot).get("isMega");
    }
}
