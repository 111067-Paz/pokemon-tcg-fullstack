package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;

import java.util.Arrays;

/**
 * Registry of xy1 attacks that force a Pokemon switch (active &lt;-&gt; bench).
 * Centralizes which side switches (attacker, defender, or both) and the
 * condition that must be met, so SelectionHandler does not hardcode attack names.
 */
public enum ForcedSwitchAttack {

    /** Volbeat: attacker picks which of the defender's Benched Pokemon becomes Active. */
    LURING_GLOW("Luring Glow", false, true, true) {
        @Override
        public boolean conditionMet(AttackContext context, CoinFlipper coinFlipper) {
            return true;
        }
    },

    /** Krookodile: defender switches Active with one of their Benched Pokemon (defender's own choice). */
    KNOCK_BACK("Knock Back", false, true, false) {
        @Override
        public boolean conditionMet(AttackContext context, CoinFlipper coinFlipper) {
            return true;
        }
    },

    /** Blastoise-EX: attacker switches their own Active, then defender also switches (defender's own choice). */
    RAPID_SPIN("Rapid Spin", true, true, false) {
        @Override
        public boolean conditionMet(AttackContext context, CoinFlipper coinFlipper) {
            return true;
        }
    },

    /** Froakie: if the coin flip is Heads, attacker switches their own Active. */
    BOUNCE("Bounce", true, false, false) {
        @Override
        public boolean conditionMet(AttackContext context, CoinFlipper coinFlipper) {
            return coinFlipper.flipCoin();
        }
    },

    /** Emolga-EX: if Energy was attached this turn, attacker switches their own Active. */
    ENERGY_GLIDE("Energy Glide", true, false, false) {
        @Override
        public boolean conditionMet(AttackContext context, CoinFlipper coinFlipper) {
            return context.getGameState().getTurnFlags().isHasAttachedEnergy();
        }
    };

    private final String attackName;
    private final boolean switchesAttacker;
    private final boolean switchesDefender;
    private final boolean defenderTargetChosenByAttacker;

    ForcedSwitchAttack(String attackName, boolean switchesAttacker, boolean switchesDefender,
                        boolean defenderTargetChosenByAttacker) {
        this.attackName = attackName;
        this.switchesAttacker = switchesAttacker;
        this.switchesDefender = switchesDefender;
        this.defenderTargetChosenByAttacker = defenderTargetChosenByAttacker;
    }

    /** Each attack encapsulates its own trigger condition (e.g. coin flip, energy attached this turn). */
    public abstract boolean conditionMet(AttackContext context, CoinFlipper coinFlipper);

    public boolean switchesAttacker() {
        return switchesAttacker;
    }

    public boolean switchesDefender() {
        return switchesDefender;
    }

    /** True if the attacker (not the defender) picks which Benched Pokemon the defender switches in. */
    public boolean isDefenderTargetChosenByAttacker() {
        return defenderTargetChosenByAttacker;
    }

    public static ForcedSwitchAttack fromAttackName(String attackName) {
        if (attackName == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(attack -> attack.attackName.equalsIgnoreCase(attackName))
                .findFirst()
                .orElse(null);
    }
}
