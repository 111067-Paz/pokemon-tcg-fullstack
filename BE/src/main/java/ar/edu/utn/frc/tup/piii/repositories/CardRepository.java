package ar.edu.utn.frc.tup.piii.repositories;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for Card entity.
 * Provides CRUD operations and custom queries for cards.
 */
@Repository
public interface CardRepository extends JpaRepository<Card, UUID>, JpaSpecificationExecutor<Card> {

    /**
     * Find a card by its API ID.
     *
     * @param apiId the API ID to search for
     * @return Optional containing the card if found
     */
    Optional<Card> findByApiId(String apiId);

    /**
     * Find all cards matching any of the given API IDs.
     *
     * @param apiIds list of API IDs to search for
     * @return list of cards matching the API IDs
     */
    List<Card> findByApiIdIn(List<String> apiIds);

    /**
     * Find all cards belonging to a specific set.
     *
     * @param setCode the set code to search for
     * @return list of cards in the set
     */
    List<Card> findBySetCode(String setCode);

    /**
     * Find cards by name (case-insensitive).
     *
     * @param name the name to search for
     * @return list of cards matching the name
     */
    List<Card> findByNameContainingIgnoreCase(String name);

    /**
     * Find all cards of a specific supertype.
     *
     * @param supertype the supertype to search for
     * @return list of cards of the supertype
     */
    List<Card> findBySupertype(CardSupertype supertype);

    @Query("SELECT c FROM Card c WHERE " +
            "(TYPE(c) = EnergyCard AND TREAT(c AS EnergyCard).energyType = :energyType) OR " +
            "(TYPE(c) = PokemonCard AND TREAT(c AS PokemonCard).pokemonType = :energyType)")
    List<Card> findByEnergyType(EnergyType energyType);

    /**
     * Find all pokemon cards of a specific evolution stage.
     *
     * @param stage the evolution stage to search for
     * @return list of pokemon cards matching the stage
     */
    @Query("SELECT c FROM PokemonCard c WHERE " +
            "(c.stage = :stage AND c.isEx = false AND c.isMega = false) OR " +
            "(:stage = ar.edu.utn.frc.tup.piii.enums.PokemonStage.EX AND c.isEx = true AND c.isMega = false) OR " +
            "(:stage = ar.edu.utn.frc.tup.piii.enums.PokemonStage.MEGA AND c.isMega = true)")
    List<Card> findByStage(PokemonStage stage);

    /**
     * Check if a card with given API ID exists.
     *
     * @param apiId the API ID to check
     * @return true if card exists, false otherwise
     */
    boolean existsByApiId(String apiId);
}
