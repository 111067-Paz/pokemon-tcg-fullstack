package ar.edu.utn.frc.tup.piii.external;

import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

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
    public void run(ApplicationArguments args) {
        try {
            if (cardRepository.count() == 0) {
                log.info("Cards table is empty. Importing set {}...", DEFAULT_SET);
                cardCacheService.loadCardsFromApi(DEFAULT_SET);
                log.info("Import complete.");
            } else {
                log.info("Cards already loaded. Skipping import.");
            }
        } catch (Exception exception) {
            log.error("Error during application startup", exception);
        }
    }
}
