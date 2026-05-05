package ar.edu.utn.frc.tup.piii.services.game.model;

import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class PokemonInPlay {
    private UUID inPlayId;
    private int currentHp;
    private int damageCounters;
    private Set<SpecialCondition> conditions;
    private boolean isActive;
    
    // For the MVP context, we might lack the full CardDTO, but we need these fields 
    // to check rules (like HP, type, weakness) over the baseCard.
    // I will mock those primitive needs for now.
    private int maxHp;
    private boolean isEx;
    private String name;
    private String type;
    private String weakness;
    private String resistance;

    public PokemonInPlay(UUID inPlayId, int maxHp, boolean isEx, String name, String type) {
        this.inPlayId = inPlayId;
        this.maxHp = maxHp;
        this.currentHp = maxHp;
        this.isEx = isEx;
        this.name = name;
        this.type = type;
        this.damageCounters = 0;
        this.conditions = new HashSet<>();
    }

    public void takeDamage(int amount) {
        this.damageCounters += amount;
    }

    public void heal(int amount) {
        this.damageCounters = Math.max(0, this.damageCounters - amount);
    }

    public void applyCondition(SpecialCondition cond) {
        // Handle mutual exclusivity: ASLEEP, CONFUSED, PARALYZED
        if (cond == SpecialCondition.ASLEEP || cond == SpecialCondition.CONFUSED || cond == SpecialCondition.PARALYZED) {
            this.conditions.remove(SpecialCondition.ASLEEP);
            this.conditions.remove(SpecialCondition.CONFUSED);
            this.conditions.remove(SpecialCondition.PARALYZED);
        }
        this.conditions.add(cond);
    }

    public void removeAllConditions() {
        this.conditions.clear();
    }

    public boolean isKnockedOut() {
        return this.damageCounters * 10 >= this.maxHp;
    }
}

