package ar.edu.utn.frc.tup.piii.specifications;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import org.springframework.data.jpa.domain.Specification;

/**
 * JPA Specifications for filtering Card entities in the database dynamically.
 */
public final class CardSpecifications {

    private CardSpecifications() {
        // Private constructor to prevent instantiation
    }

    /**
     * Filter cards by set code.
     *
     * @param setCode the set code to match
     * @return Specification for the query
     */
    public static Specification<Card> hasSetCode(String setCode) {
        return (cardRoot, criteriaQuery, criteriaBuilder) -> criteriaBuilder.equal(
                cardRoot.get("setCode"),
                setCode
        );
    }

    /**
     * Filter cards whose name contains the search term (case-insensitive).
     *
     * @param name the search term
     * @return Specification for the query
     */
    public static Specification<Card> nameContains(String name) {
        return (cardRoot, criteriaQuery, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(cardRoot.get("name")),
                "%" + name.toLowerCase() + "%"
        );
    }

    /**
     * Filter cards by supertype (e.g. POKEMON, ENERGY, TRAINER).
     *
     * @param supertype the supertype to match
     * @return Specification for the query
     */
    public static Specification<Card> hasSupertype(CardSupertype supertype) {
        return (cardRoot, criteriaQuery, criteriaBuilder) -> criteriaBuilder.equal(
                cardRoot.get("supertype"),
                supertype
        );
    }

    /**
     * Filter cards by energy type.
     * Matches energyType field on EnergyCard or pokemonType field on PokemonCard.
     *
     * @param energyType the energy type to match
     * @return Specification for the query
     */
    public static Specification<Card> hasEnergyType(EnergyType energyType) {
        return (cardRoot, criteriaQuery, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.and(
                        criteriaBuilder.equal(cardRoot.type(), EnergyCard.class),
                        criteriaBuilder.equal(
                                criteriaBuilder.treat(cardRoot, EnergyCard.class).get("energyType"),
                                energyType
                        )
                ),
                criteriaBuilder.and(
                        criteriaBuilder.equal(cardRoot.type(), PokemonCard.class),
                        criteriaBuilder.equal(
                                criteriaBuilder.treat(cardRoot, PokemonCard.class).get("pokemonType"),
                                energyType
                        )
                )
        );
    }

    /**
     * Filter pokemon cards by stage, including EX/MEGA specific criteria.
     *
     * <p>BASIC/STAGE_1/STAGE_2 match the real evolutionary stage regardless of the
     * isEx/isMega flags: per XY1 rules, a Basic Pokemon-EX is still a Basic Pokemon
     * in play, so it must appear under both the Basic filter and the EX filter
     * (non-exclusive filters, by design). Same logic for Mega: a Mega-EX (e.g.
     * "M Venusaur-EX") must appear under both the Mega filter and the EX filter.</p>
     *
     * @param stage the pokemon evolution stage to match
     * @return Specification for the query
     */
    public static Specification<Card> hasStage(PokemonStage stage) {
        return (cardRoot, criteriaQuery, criteriaBuilder) -> {
            var pokemonPath = criteriaBuilder.treat(cardRoot, PokemonCard.class);
            var isPokemon = criteriaBuilder.equal(cardRoot.type(), PokemonCard.class);
            var matchesStage = criteriaBuilder.equal(pokemonPath.get("stage"), stage);

            if (stage == PokemonStage.EX) {
                return criteriaBuilder.and(
                        isPokemon,
                        criteriaBuilder.or(
                                matchesStage,
                                criteriaBuilder.equal(pokemonPath.get("isEx"), true)
                        )
                );
            } else if (stage == PokemonStage.MEGA) {
                return criteriaBuilder.and(
                        isPokemon,
                        criteriaBuilder.or(
                                matchesStage,
                                criteriaBuilder.equal(pokemonPath.get("isMega"), true)
                        )
                );
            } else {
                return criteriaBuilder.and(isPokemon, matchesStage);
            }
        };
    }
}
