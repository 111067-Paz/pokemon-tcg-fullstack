package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EnergyCutoffAttackEffectTest {

    private EnergyCutoffAttackEffect effect;
    private CoinFlipper coinFlipper;
    private AttackContext context;
    private PokemonInPlay defender;
    private PlayerState attackerPlayer;
    private PlayerState defenderPlayer;

    @BeforeEach
    void setUp() {
        coinFlipper = mock(CoinFlipper.class);
        effect = new EnergyCutoffAttackEffect(coinFlipper);
        context = mock(AttackContext.class);
        defender = mock(PokemonInPlay.class);
        attackerPlayer = mock(PlayerState.class);
        defenderPlayer = mock(PlayerState.class);

        when(context.getActiveDefender()).thenReturn(defender);
        when(context.getAttackerPlayer()).thenReturn(attackerPlayer);
        when(context.getDefenderPlayer()).thenReturn(defenderPlayer);
        when(attackerPlayer.getUserId()).thenReturn(1L);
        when(defenderPlayer.getUserId()).thenReturn(2L);

        List<GameEvent> events = new ArrayList<>();
        when(context.getEvents()).thenReturn(events);

        // Defender details
        CardInstance defenderCardInstance = mock(CardInstance.class);
        CardDTO defenderCardDef = CardDTO.builder().name("Active Defender").build();
        when(defender.getBaseCard()).thenReturn(defenderCardInstance);
        when(defenderCardInstance.getCardDefinition()).thenReturn(defenderCardDef);
    }

    @Test
    void supports_shouldReturnTrue_forEnergyCutoff() {
        assertTrue(effect.supports("Energy Cutoff"));
        assertTrue(effect.supports("energy cutoff"));
    }

    @Test
    void supports_shouldReturnFalse_forOtherAttacks() {
        assertFalse(effect.supports("Ember"));
        assertFalse(effect.supports(null));
    }

    @Test
    void execute_shouldNotDiscard_whenAttackFailed() {
        when(context.isAttackFailed()).thenReturn(true);

        effect.execute(context);

        verifyNoInteractions(coinFlipper);
        verify(defender, never()).getAttachedEnergies();
    }

    @Test
    void execute_shouldDiscardEnergy_whenHeadsAndDefenderHasEnergy() {
        when(context.isAttackFailed()).thenReturn(false);
        when(coinFlipper.flipCoin()).thenReturn(true); // HEADS

        List<CardInstance> attachedEnergies = new ArrayList<>();
        CardInstance energy = new CardInstance(UUID.randomUUID(), CardDTO.builder().name("Fire Energy").build());
        attachedEnergies.add(energy);
        when(defender.getAttachedEnergies()).thenReturn(attachedEnergies);

        List<CardInstance> discardPile = new ArrayList<>();
        when(defenderPlayer.getDiscardPile()).thenReturn(discardPile);

        effect.execute(context);

        verify(coinFlipper, times(1)).flipCoin();
        assertTrue(attachedEnergies.isEmpty());
        assertEquals(1, discardPile.size());
        assertEquals(energy, discardPile.get(0));

        List<GameEvent> events = context.getEvents();
        assertEquals(2, events.size());
        assertEquals("COIN_FLIP", events.get(0).getType());
        assertTrue(events.get(0).getMessage().contains("HEADS"));
        assertEquals("CARD_DISCARDED", events.get(1).getType());
        assertTrue(events.get(1).getMessage().contains("Discarded Fire Energy"));
    }

    @Test
    void execute_shouldNotDiscardEnergy_whenTails() {
        when(context.isAttackFailed()).thenReturn(false);
        when(coinFlipper.flipCoin()).thenReturn(false); // TAILS

        effect.execute(context);

        verify(coinFlipper, times(1)).flipCoin();
        verify(defender, never()).getAttachedEnergies();

        List<GameEvent> events = context.getEvents();
        assertEquals(1, events.size());
        assertEquals("COIN_FLIP", events.get(0).getType());
        assertTrue(events.get(0).getMessage().contains("TAILS"));
    }

    @Test
    void execute_shouldNotDiscardEnergy_whenHeadsButDefenderHasNoEnergy() {
        when(context.isAttackFailed()).thenReturn(false);
        when(coinFlipper.flipCoin()).thenReturn(true); // HEADS
        when(defender.getAttachedEnergies()).thenReturn(new ArrayList<>());

        effect.execute(context);

        verify(coinFlipper, times(1)).flipCoin();
        List<GameEvent> events = context.getEvents();
        assertEquals(1, events.size());
        assertEquals("COIN_FLIP", events.get(0).getType());
        assertTrue(events.get(0).getMessage().contains("HEADS"));
    }
}
