package ar.edu.utn.frc.tup.piii.external;

import ar.edu.utn.frc.tup.piii.exceptions.ExternalServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Client for Pokemon TCG API v2.
 * This is the ONLY component allowed to call the Pokemon TCG API.
 */
@Component
@Slf4j
public class PokemonTcgApiClient {

    /**
     * Base URL for Pokemon TCG API.
     */
    private static final String BASE_URL = "https://api.pokemontcg.io/v2";

    /**
     * Page size for API requests.
     */
    private static final int PAGE_SIZE = 250;

    /**
     * Max attempts per page before giving up on a transient network/5xx error.
     */
    private static final int MAX_RETRY_ATTEMPTS = 3;

    /**
     * Fixed backoff between retry attempts.
     */
    private static final long RETRY_BACKOFF_MILLIS = 300L;

    /**
     * RestTemplate for making HTTP requests.
     */
    private final RestTemplate restTemplate;

    /**
     * Default constructor for Spring Boot dependency injection.
     */
    public PokemonTcgApiClient() {
        this(new RestTemplate());
    }

    /**
     * package-private constructor for unit testing with mocked RestTemplate.
     */
    PokemonTcgApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Fetch all cards from a specific set from Pokemon TCG API.
     *
     * @param setCode the set code to fetch cards for (e.g., "xy1")
     * @return list of card responses from the API
     */
    public List<PokemonTcgCardResponse> getCardsBySet(String setCode) {
        List<PokemonTcgCardResponse> allCards = new ArrayList<>();

        try {
            int offset = 0;
            boolean hasMore = true;

            while (hasMore) {
                String url = String.format(
                    "%s/cards?q=set.id:%s&pageSize=%d&offset=%d",
                    BASE_URL, setCode, PAGE_SIZE, offset
                );

                log.info("Fetching cards from: {}", url);

                PokemonTcgApiResponse response = fetchPageWithRetry(url);

                if (response == null || response.getData() == null) {
                    log.warn("No data found in response for set: {}", setCode);
                    break;
                }

                List<PokemonTcgCardResponse> data = response.getData();
                if (data.isEmpty()) {
                    hasMore = false;
                    break;
                }

                allCards.addAll(data);

                Integer pageSize = response.getPageSize();
                Integer totalCount = response.getTotalCount();

                if (pageSize != null && totalCount != null) {
                    offset += pageSize;
                    hasMore = offset < totalCount;
                } else {
                    hasMore = false;
                }
            }

            log.info("Successfully fetched {} cards for set: {}", allCards.size(), setCode);
        } catch (Exception exception) {
            log.error("Error fetching cards from Pokemon TCG API for set: {}", setCode, exception);
            throw new ExternalServiceException("Failed to fetch cards from external Pokemon TCG API for set: " + setCode, exception);
        }

        return allCards;
    }

    /**
     * Fetches a single page, retrying on transient network/5xx errors only.
     * Client errors (4xx) and other failures are not retried — they will not
     * succeed on a second attempt.
     */
    private PokemonTcgApiResponse fetchPageWithRetry(String url) {
        int attempt = 1;
        while (true) {
            try {
                return restTemplate.getForObject(url, PokemonTcgApiResponse.class);
            } catch (ResourceAccessException | HttpServerErrorException transientError) {
                if (attempt >= MAX_RETRY_ATTEMPTS) {
                    throw transientError;
                }
                log.warn("Transient error fetching page (attempt {}/{}): {}", attempt, MAX_RETRY_ATTEMPTS, transientError.getMessage());
                sleepBeforeRetry();
                attempt++;
            }
        }
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(RETRY_BACKOFF_MILLIS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
