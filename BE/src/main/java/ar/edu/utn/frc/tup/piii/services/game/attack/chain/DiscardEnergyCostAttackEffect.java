package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves the self-discard cost of xy1 attacks whose effect text begins with
 * "Discard ... Energy attached to this Pokemon", e.g.:
 * <ul>
 *   <li>Slugma "Flamethrower": Discard an Energy attached to this Pokemon. (any 1)</li>
 *   <li>Simisear "Flamethrower": Discard a Fire Energy attached to this Pokemon. (1 Fire)</li>
 *   <li>Talonflame "Flare Blitz": Discard all Fire Energy attached to this Pokemon.</li>
 *   <li>Raichu "Thunderbolt": Discard all Energy attached to this Pokemon.</li>
 * </ul>
 *
 * <p>Note "Flamethrower" is shared by two cards with different costs (any vs Fire), so the
 * specific behavior is read from the per-instance {@code effectText} rather than the name.
 * The energy required to even declare these attacks is already validated upstream
 * (EnergyValidationHandler / RuleValidator), so the matching Energy is normally present;
 * if it somehow is not, this is a graceful no-op.
 */
@Component
public class DiscardEnergyCostAttackEffect implements AttackEffectStrategy {

    private static final Pattern DISCARD_ENERGY_COST = Pattern.compile(
            "^Discard (all|an?) (?:(\\w+) )?Energy attached to this Pok[ée]mon",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    public boolean supports(String attackName) {
        if (attackName == null) {
            return false;
        }
        return switch (attackName.toLowerCase()) {
            case "flamethrower", "fireworks", "rainbow spear",
                 "fire tail slap", "flare blitz", "thunderbolt" -> true;
            default -> false;
        };
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        String effectText = context.getEffectText();
        if (effectText == null) {
            return;
        }

        Matcher matcher = DISCARD_ENERGY_COST.matcher(effectText.trim());
        if (!matcher.lookingAt()) {
            return; // The supported name carried a different effect text; nothing to discard.
        }

        boolean discardAll = "all".equalsIgnoreCase(matcher.group(1));
        EnergyType requiredType = parseEnergyType(matcher.group(2));

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker == null || attacker.getAttachedEnergies() == null) {
            return;
        }

        List<CardInstance> matching = new ArrayList<>();
        for (CardInstance energy : attacker.getAttachedEnergies()) {
            if (requiredType == null || requiredType == energy.getCardDefinition().getEnergyType()) {
                matching.add(energy);
            }
        }
        if (matching.isEmpty()) {
            return;
        }

        List<CardInstance> toDiscard = discardAll ? matching : List.of(matching.get(0));
        attacker.getAttachedEnergies().removeAll(toDiscard);

        PlayerState attackerPlayer = context.getAttackerPlayer();
        attackerPlayer.getDiscardPile().addAll(toDiscard);

        context.getEvents().add(new GameEvent(
                "ENERGY_DISCARDED",
                context.getAttackName() + ": discarded " + toDiscard.size() + " Energy from "
                        + attacker.getBaseCard().getCardDefinition().getName(),
                attackerPlayer.getUserId()
        ));
    }

    private EnergyType parseEnergyType(String typeWord) {
        if (typeWord == null) {
            return null; // "Discard an Energy ..." -> any energy type
        }
        try {
            return EnergyType.valueOf(typeWord.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null; // Defensive: unknown type word, treat as any rather than crash.
        }
    }
}
