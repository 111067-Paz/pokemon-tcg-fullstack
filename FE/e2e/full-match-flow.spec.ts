import { test, expect } from '@playwright/test';
import {
  newTrainer,
  registerTrainer,
  createRoom,
  joinHostRoom,
  markReady,
  selectActivePokemon,
  clickConfirmPlacement,
  startBattleAfterPlacement
} from './helpers';

/**
 * Full happy-path E2E: register two trainers (each gets a valid 60-card
 * starter deck automatically — UserServiceImpl.createDefaultDeckForUser),
 * join the same match in the lobby, complete setup (mulligan + Active
 * Pokémon placement), and execute the first turn against the real backend.
 *
 * Requires both servers running beforehand:
 *   BE: mvn spring-boot:run   (port 8080)
 *   FE: ng serve              (port 4200)
 */
test('two trainers create a deck, join a match, and play through the first turn', async ({ browser }) => {
  const hostContext = await browser.newContext();
  const guestContext = await browser.newContext();
  const hostPage = await hostContext.newPage();
  const guestPage = await guestContext.newPage();

  try {
    const host = newTrainer('host');
    const guest = newTrainer('guest');
    const roomName = `e2e-room-${Date.now()}`;

    await registerTrainer(hostPage, host);
    await registerTrainer(guestPage, guest);

    await createRoom(hostPage, roomName);
    await joinHostRoom(guestPage, host.username);

    // Only mark ready once both players are actually in the room (match status
    // SETUP) — readying up while alone (status WAITING) hits a real backend
    // bug: MatchSetupService.setPlayerReady() throws IllegalStateException,
    // which isn't mapped in GlobalExceptionHandler and surfaces as a 500.
    await markReady(hostPage, host.username);
    await markReady(guestPage, guest.username);

    // Both players redirected to the same match once the room is full and ready.
    await expect(hostPage).toHaveURL(/\/game\//, { timeout: 20_000 });
    await expect(guestPage).toHaveURL(/\/game\//, { timeout: 20_000 });

    // Mulligan + Active selection only touch each player's own local hand UI,
    // so they're safe to run concurrently.
    await Promise.all([
      selectActivePokemon(hostPage),
      selectActivePokemon(guestPage)
    ]);

    // Confirming placement mutates the shared match GameState server-side, so
    // clicking both at the exact same instant races the optimistic lock on the
    // match row. The loser gets a 409 on its private error queue and
    // ActionService retries it once automatically — regression guard for that
    // retry path (see clickConfirmPlacement's doc).
    await Promise.all([
      clickConfirmPlacement(hostPage),
      clickConfirmPlacement(guestPage)
    ]);

    await Promise.all([
      startBattleAfterPlacement(hostPage),
      startBattleAfterPlacement(guestPage)
    ]);

    // RF-01b regression guard: the first turn must skip the DRAW phase entirely,
    // so whichever player goes first sees "END TURN" directly (never "DRAW").
    const endTurnButton = (page: typeof hostPage) => page.getByRole('button', { name: /end\s*turn/i });
    const drawButton = (page: typeof hostPage) => page.getByRole('button', { name: 'DRAW', exact: true });

    const hostHasFirstTurn = await endTurnButton(hostPage).isVisible({ timeout: 15_000 }).catch(() => false);
    const activePage = hostHasFirstTurn ? hostPage : guestPage;
    const otherPage = hostHasFirstTurn ? guestPage : hostPage;

    await expect(endTurnButton(activePage)).toBeVisible({ timeout: 15_000 });
    await expect(drawButton(activePage)).toHaveCount(0);

    await endTurnButton(activePage).click();

    // Turn passes to the other player, who is now in their DRAW phase.
    await expect(drawButton(otherPage)).toBeVisible({ timeout: 15_000 });
  } finally {
    await hostContext.close();
    await guestContext.close();
  }
});
