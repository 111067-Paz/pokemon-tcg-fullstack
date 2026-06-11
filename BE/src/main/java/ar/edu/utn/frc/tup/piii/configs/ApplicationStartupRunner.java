package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Application startup runner that imports cards from Pokemon TCG API
 * if the cards table is empty.
 */
@Component
@AllArgsConstructor
@Slf4j
public class ApplicationStartupRunner implements ApplicationRunner {

    /**
     * Card cache service for managing cards.
     */
    private final CardCacheService cardCacheService;

    /**
     * Card repository for database access.
     */
    private final CardRepository cardRepository;

    /**
     * Default set to import on startup.
     */
    private static final String DEFAULT_SET = "xy1";

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            if (cardCacheService.isCacheEmpty()) {
                log.info("Cards table is empty. Importing set {}...", DEFAULT_SET);
                cardCacheService.loadCardsFromApi(DEFAULT_SET);
                log.info("Import complete.");
            } else {
                log.info("Cards already loaded. Skipping import.");
                
                // Self-healing database migration for old parseStage stage mapping
                List<Card> allCards = cardRepository.findAll();
                List<Card> cardsToUpdate = new ArrayList<>();
                for (Card card : allCards) {
                    if (card instanceof PokemonCard pokemonCard) {
                        PokemonStage correctStage = determineCorrectStage(pokemonCard.getSubtypes(), pokemonCard.getEvolvesFrom());
                        if (pokemonCard.getStage() != correctStage) {
                            pokemonCard.setStage(correctStage);
                            cardsToUpdate.add(pokemonCard);
                        }
                    }
                }
                if (!cardsToUpdate.isEmpty()) {
                    cardRepository.saveAll(cardsToUpdate);
                    log.info("Self-healing: Fixed stages for {} cached Pokémon cards.", cardsToUpdate.size());
                }
            }
        } catch (Exception exception) {
            log.error("Error during application startup", exception);
        }
    }

    private PokemonStage determineCorrectStage(List<String> subtypes, String evolvesFrom) {
        if (subtypes == null || subtypes.isEmpty()) {
            return PokemonStage.BASIC;
        }

        for (String subtype : subtypes) {
            if ("Stage 1".equalsIgnoreCase(subtype)) {
                return PokemonStage.STAGE_1;
            }
            if ("Stage 2".equalsIgnoreCase(subtype)) {
                return PokemonStage.STAGE_2;
            }
            if ("Mega".equalsIgnoreCase(subtype) || "MEGA".equalsIgnoreCase(subtype)) {
                return PokemonStage.MEGA;
            }
            if ("Basic".equalsIgnoreCase(subtype)) {
                return PokemonStage.BASIC;
            }
        }

        if (subtypes.stream().anyMatch("EX"::equalsIgnoreCase)) {
            if (evolvesFrom != null && !evolvesFrom.isBlank()) {
                return PokemonStage.MEGA;
            }
            return PokemonStage.BASIC;
        }

        if (evolvesFrom != null && !evolvesFrom.isBlank()) {
            return PokemonStage.STAGE_1;
        }

        return PokemonStage.BASIC;
    }
}
