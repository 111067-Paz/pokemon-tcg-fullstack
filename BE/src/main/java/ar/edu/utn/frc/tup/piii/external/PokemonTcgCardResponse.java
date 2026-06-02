package ar.edu.utn.frc.tup.piii.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for Pokemon TCG API card data.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class PokemonTcgCardResponse {

    /**
     * Card ID from API.
     */
    private String id;

    /**
     * Card name.
     */
    private String name;

    /**
     * Card supertype (Pokémon, Energy, Trainer).
     */
    private String supertype;

    /**
     * Card subtypes.
     */
    private List<String> subtypes;

    /**
     * Pokemon energy types (e.g. Grass, Fire, Water).
     */
    private List<String> types;

    /**
     * Health points (for Pokemon cards).
     */
    private String hp;

    /**
     * Pokemon this card evolves from.
     */
    private String evolvesFrom;

    /**
     * List of attacks.
     */
    private List<AttackResponse> attacks;

    /**
     * List of abilities.
     */
    private List<AbilityResponse> abilities;

    /**
     * List of weaknesses.
     */
    private List<EffectResponse> weaknesses;

    /**
     * List of resistances.
     */
    private List<EffectResponse> resistances;

    /**
     * Retreat cost.
     */
    private List<String> retreatCost;

    /**
     * Card images.
     */
    private ImageResponse images;

    /**
     * Rules and effect text for Trainer and Special Energy cards.
     */
    private List<String> rules;

    /**
     * Set information.
     */
    private SetResponse set;

    /**
     * Attack response nested DTO.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AttackResponse {
        /**
         * Attack name.
         */
        private String name;

        /**
         * Energy cost.
         */
        private List<String> cost;

        /**
         * Damage amount.
         */
        private String damage;

        /**
         * Effect text.
         */
        private String text;
    }

    /**
     * Ability response nested DTO.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AbilityResponse {
        /**
         * Ability name.
         */
        private String name;

        /**
         * Effect text.
         */
        private String text;

        /**
         * Ability type.
         */
        private String type;
    }

    /**
     * Weakness/Resistance response nested DTO.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EffectResponse {
        /**
         * Attribute type.
         */
        private String type;

        /**
         * Attribute value.
         */
        private String value;
    }

    /**
     * Image response nested DTO.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ImageResponse {
        /**
         * Small image URL.
         */
        private String small;

        /**
         * Large image URL.
         */
        private String large;
    }

    /**
     * Set response nested DTO.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SetResponse {
        /**
         * Set ID.
         */
        private String id;

        /**
         * Set name.
         */
        private String name;
    }
}
