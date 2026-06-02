package ar.edu.utn.frc.tup.piii.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response wrapper for Pokemon TCG API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PokemonTcgApiResponse {

    /**
     * List of card responses.
     */
    private List<PokemonTcgCardResponse> data;

    /**
     * Current page index.
     */
    private Integer page;

    /**
     * Page size requested.
     */
    private Integer pageSize;

    /**
     * Number of items in this page.
     */
    private Integer count;

    /**
     * Total number of items.
     */
    private Integer totalCount;
}
