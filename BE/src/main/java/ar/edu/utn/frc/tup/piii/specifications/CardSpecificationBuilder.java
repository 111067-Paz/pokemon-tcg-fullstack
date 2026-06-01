package ar.edu.utn.frc.tup.piii.specifications;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Registry-based Factory for dynamic JPA Specifications.
 * Uses functional streams to compose specifications, avoiding conditional coupling (OCP compliant).
 */
public final class CardSpecificationBuilder {

    /**
     * A registry of functions that map a search request to its respective JPA specification.
     * Evaluates dynamically and returns null if a filter is not active.
     */
    private static final List<Function<CardSearchRequest, Specification<Card>>> FILTER_REGISTRY = List.of(
            searchRequest -> (searchRequest.getSetCode() != null && !searchRequest.getSetCode().isBlank())
                    ? CardSpecifications.hasSetCode(searchRequest.getSetCode()) : null,
            searchRequest -> (searchRequest.getName() != null && !searchRequest.getName().isBlank())
                    ? CardSpecifications.nameContains(searchRequest.getName()) : null,
            searchRequest -> searchRequest.getSupertype() != null
                    ? CardSpecifications.hasSupertype(searchRequest.getSupertype()) : null,
            searchRequest -> searchRequest.getEnergyType() != null
                    ? CardSpecifications.hasEnergyType(searchRequest.getEnergyType()) : null,
            searchRequest -> searchRequest.getStage() != null
                    ? CardSpecifications.hasStage(searchRequest.getStage()) : null
    );

    private CardSpecificationBuilder() {
        // Private constructor to prevent instantiation
    }

    /**
     * Builds a unified dynamic JPA Specification from the search criteria.
     * Maps, filters, and reduces the active specs using a clean functional stream.
     *
     * @param request the search request criteria
     * @return composed Specification, or null if no filters are active or request is null
     */
    public static Specification<Card> fromRequest(CardSearchRequest request) {
        if (request == null) {
            return null;
        }

        // Apply all filters from the registry and filter out nulls (inactive specifications)
        List<Specification<Card>> activeSpecifications = FILTER_REGISTRY.stream()
                .map(filter -> filter.apply(request))
                .filter(Objects::nonNull)
                .toList();

        if (activeSpecifications.isEmpty()) {
            return null;
        }

        // Reduce using clean composition starting with a default true conjunction (tautology)
        return activeSpecifications.stream()
                .reduce(
                        Specification.where((cardRoot, criteriaQuery, criteriaBuilder) -> criteriaBuilder.conjunction()),
                        Specification::and
                );
    }
}
