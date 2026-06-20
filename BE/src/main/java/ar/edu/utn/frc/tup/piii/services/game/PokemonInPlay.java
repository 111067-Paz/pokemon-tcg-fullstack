package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PokemonInPlay {
    private UUID inPlayId;
    private CardInstance baseCard;
    private int currentHp;
    private int damageCounters;
    private List<CardInstance> attachedEnergies = new ArrayList<>();
    private CardInstance attachedTool;
    private List<CardInstance> preEvolutions = new ArrayList<>();
    private Set<SpecialCondition> conditions = new HashSet<>();
    private int turnEnteredPlay;
    private boolean isActive;
        //TODO: REVISAR LOGICA NO DEBERIA IR ACA VA EN SERVIS FIX TEMPORAL
    /**
     * Backward-compatible constructor for existing tests.
     * Prevents compilation breakage by mapping parameters to the unifed Flyweight CardInstance structure.
     */
    public PokemonInPlay(UUID inPlayId, int hp, boolean isEx, String name, String type) {
        this.inPlayId = inPlayId;
        this.currentHp = hp;
        this.damageCounters = 0;
        this.isActive = false;

        ar.edu.utn.frc.tup.piii.enums.EnergyType energyEnum = null;
        if (type != null) {
            try {
                energyEnum = ar.edu.utn.frc.tup.piii.enums.EnergyType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Fallback for custom strings
            }
        }

        CardDTO dto = CardDTO.builder()
                .name(name)
                .hp(hp)
                .supertype(ar.edu.utn.frc.tup.piii.enums.CardSupertype.POKEMON)
                .pokemonType(energyEnum)
                .isEx(isEx)
                .isMega(false)
                .build();

        this.baseCard = new CardInstance(UUID.randomUUID(), dto);
    }

    public void takeDamage(int counters) {
        this.damageCounters += counters;
        this.currentHp = Math.max(0, this.currentHp - (counters * 10));
    }

    public boolean isKnockedOut() {
        return this.currentHp <= 0;
    }

    public boolean isEx() {
        return baseCard != null && baseCard.getCardDefinition() != null 
                && Boolean.TRUE.equals(baseCard.getCardDefinition().getIsEx());
    }

    public void applyCondition(SpecialCondition condition) {
        this.conditions.add(condition);
    }

    public String getWeakness() {
        return baseCard != null && baseCard.getCardDefinition() != null 
                ? baseCard.getCardDefinition().getWeakness() : null;
    }

    public void setWeakness(String weakness) {
        ensureCardDefinitionExists();
        baseCard.getCardDefinition().setWeakness(weakness);
    }

    public Integer getWeaknessMult() {
        return baseCard != null && baseCard.getCardDefinition() != null 
                ? baseCard.getCardDefinition().getWeaknessMult() : null;
    }

    public String getResistance() {
        return baseCard != null && baseCard.getCardDefinition() != null 
                ? baseCard.getCardDefinition().getResistance() : null;
    }

    public void setResistance(String resistance) {
        ensureCardDefinitionExists();
        baseCard.getCardDefinition().setResistance(resistance);
    }

    public Integer getResistanceValue() {
        return baseCard != null && baseCard.getCardDefinition() != null 
                ? baseCard.getCardDefinition().getResistanceValue() : null;
    }

    public String getType() {
        return baseCard != null && baseCard.getCardDefinition() != null && baseCard.getCardDefinition().getPokemonType() != null
                ? baseCard.getCardDefinition().getPokemonType().name() : null;
    }

    private void ensureCardDefinitionExists() {
        if (this.baseCard == null) {
            this.baseCard = new CardInstance();
        }
        if (this.baseCard.getCardDefinition() == null) {
            this.baseCard.setCardDefinition(CardDTO.builder().build());
        }
    }
}
