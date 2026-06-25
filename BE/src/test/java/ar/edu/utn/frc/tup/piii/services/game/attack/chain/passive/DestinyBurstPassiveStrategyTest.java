package ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DestinyBurstPassiveStrategyTest {

    private DestinyBurstPassiveStrategy strategy;
    private CoinFlipper coinFlipper;
    private AttackContext context;
    private PokemonInPlay attacker;
    private PokemonInPlay defender;
    private PlayerState attackerPlayer;
    private PlayerState defenderPlayer;

    @BeforeEach
    void setUp() {
        coinFlipper = mock(CoinFlipper.class);
        strategy = new DestinyBurstPassiveStrategy(coinFlipper);
        context = mock(AttackContext.class);
        attacker = mock(PokemonInPlay.class);
        defender = mock(PokemonInPlay.class);
        attackerPlayer = mock(PlayerState.class);
        defenderPlayer = mock(PlayerState.class);

        when(context.getActiveAttacker()).thenReturn(attacker);
        when(context.getActiveDefender()).thenReturn(defender);
        when(context.getAttackerPlayer()).thenReturn(attackerPlayer);
        when(context.getDefenderPlayer()).thenReturn(defenderPlayer);
        when(defenderPlayer.getUserId()).thenReturn(2L);
        when(attackerPlayer.getUserId()).thenReturn(1L);

        List<GameEvent> events = new ArrayList<>();
        when(context.getEvents()).thenReturn(events);

        // Attacker details
        CardInstance attackerCardInstance = mock(CardInstance.class);
        CardDTO attackerCardDef = CardDTO.builder().name("Active Attacker").build();
        when(attacker.getBaseCard()).thenReturn(attackerCardInstance);
        when(attackerCardInstance.getCardDefinition()).thenReturn(attackerCardDef);
    }

    @Test
    void supports_ShouldReturnTrue_ForDestinyBurst() {
        assertTrue(strategy.supports("Destiny Burst"));
        assertTrue(strategy.supports("destiny burst"));
    }

    @Test
    void supports_ShouldReturnFalse_ForOtherAbilities() {
        assertFalse(strategy.supports("Spiky Shield"));
        assertFalse(strategy.supports(null));
    }

    @Test
    void execute_ShouldNotTrigger_WhenOwnerIsNotDefender() {
        PokemonInPlay benched = mock(PokemonInPlay.class);

        strategy.execute(context, benched);

        verifyNoInteractions(coinFlipper);
        verify(attacker, never()).takeDamage(anyInt());
    }

    @Test
    void execute_ShouldNotTrigger_WhenOwnerIsNotKnockedOut() {
        when(defender.isKnockedOut()).thenReturn(false);

        strategy.execute(context, defender);

        verifyNoInteractions(coinFlipper);
        verify(attacker, never()).takeDamage(anyInt());
    }

    @Test
    void execute_ShouldFlipHeads_AndApply5DamageCounters_WhenOwnerIsKnockedOut() {
        when(defender.isKnockedOut()).thenReturn(true);
        when(coinFlipper.flipCoin()).thenReturn(true); // HEADS

        strategy.execute(context, defender);

        verify(coinFlipper, times(1)).flipCoin();
        verify(attacker, times(1)).takeDamage(5);

        List<GameEvent> events = context.getEvents();
        assertEquals(2, events.size());
        assertEquals("COIN_FLIP", events.get(0).getType());
        assertTrue(events.get(0).getMessage().contains("HEADS"));
        assertEquals("ABILITY_USED", events.get(1).getType());
        assertTrue(events.get(1).getMessage().contains("Destiny Burst triggered"));
    }

    @Test
    void execute_ShouldFlipTails_AndDoNoDamage_WhenOwnerIsKnockedOut() {
        when(defender.isKnockedOut()).thenReturn(true);
        when(coinFlipper.flipCoin()).thenReturn(false); // TAILS

        strategy.execute(context, defender);

        verify(coinFlipper, times(1)).flipCoin();
        verify(attacker, never()).takeDamage(anyInt());

        List<GameEvent> events = context.getEvents();
        assertEquals(1, events.size());
        assertEquals("COIN_FLIP", events.get(0).getType());
        assertTrue(events.get(0).getMessage().contains("TAILS"));
    }
}
