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
    
    // Temporary status fields for attacks
    private boolean hardenActive;
    private boolean immuneToAttacks;
    private Integer disabledAttackIndex;
    private Integer abilitiesDisabledTurnCount;
    private Long abilitiesDisabledSourcePlayerId;
    private boolean retreatBlocked;
    private boolean mentalPanicActive;
    private boolean attackBlocked;
    private boolean moonblastEffectActive;

    public boolean isAbilitiesDisabled() {
        return abilitiesDisabledTurnCount != null && abilitiesDisabledTurnCount > 0;
    }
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

    public PokemonInPlay(UUID inPlayId, CardInstance baseCard, int currentHp, int damageCounters,
                         List<CardInstance> attachedEnergies, CardInstance attachedTool,
                         List<CardInstance> preEvolutions, Set<SpecialCondition> conditions,
                         int turnEnteredPlay, boolean isActive) {
        this.inPlayId = inPlayId;
        this.baseCard = baseCard;
        this.currentHp = currentHp;
        this.damageCounters = damageCounters;
        this.attachedEnergies = attachedEnergies;
        this.attachedTool = attachedTool;
        this.preEvolutions = preEvolutions;
        this.conditions = conditions;
        this.turnEnteredPlay = turnEnteredPlay;
        this.isActive = isActive;
    }

    public void takeDamage(int counters) {
        this.damageCounters += counters;
        this.currentHp = Math.max(0, this.currentHp - (counters * 10));
    }

    public void heal(int points) {
        int maxHp = baseCard != null && baseCard.getCardDefinition() != null && baseCard.getCardDefinition().getHp() != null
                ? baseCard.getCardDefinition().getHp() : 100;
        int countersToHeal = points / 10;
        this.damageCounters = Math.max(0, this.damageCounters - countersToHeal);
        this.currentHp = Math.min(maxHp, this.currentHp + points);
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

    public void setWeaknessMult(Integer weaknessMult) {
        ensureCardDefinitionExists();
        baseCard.getCardDefinition().setWeaknessMult(weaknessMult);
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

    public void setResistanceValue(Integer resistanceValue) {
        ensureCardDefinitionExists();
        baseCard.getCardDefinition().setResistanceValue(resistanceValue);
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
