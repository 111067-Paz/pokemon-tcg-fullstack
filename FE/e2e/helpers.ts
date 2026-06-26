import { expect, Page } from '@playwright/test';

export interface Trainer {
  username: string;
  email: string;
  password: string;
}

export function newTrainer(label: string): Trainer {
  const unique = `${Date.now()}_${Math.floor(Math.random() * 10_000)}`;
  return {
    username: `${label}_${unique}`.slice(0, 20),
    email: `${label}_${unique}@e2e-test.local`,
    password: 'Tr41n3rPass!'
  };
}

/**
 * Registers a brand-new trainer via the UI. Registration auto-creates a valid
 * 60-card "Base Deck" on the backend (UserServiceImpl.createDefaultDeckForUser),
 * so no deck-builder interaction is needed afterwards.
 */
export async function registerTrainer(page: Page, trainer: Trainer): Promise<void> {
  await page.goto('/login');

  // Don't assume which mode the form opens in (default has flipped before across
  // edits) — drive off the actual DOM: switch mode only if the username field
  // (register-only) isn't already present.
  const usernameField = page.locator('#username');
  if (!(await usernameField.isVisible({ timeout: 10_000 }).catch(() => false))) {
    await page.getByRole('button', { name: /Reg[ií]strate aqu[ií]/i }).click({ timeout: 10_000 });
    await expect(usernameField).toBeVisible({ timeout: 10_000 });
  }

  await usernameField.fill(trainer.username);
  await page.locator('#email').fill(trainer.email);
  await page.locator('#password').fill(trainer.password);
  await page.getByRole('button', { name: 'Registrar Entrenador' }).click();

  await expect(page).toHaveURL(/\/dashboard$/, { timeout: 15_000 });
}

/**
 * The deck dropdown (aria-labelledby="label-deck", accessible name "Deck") starts
 * showing "No decks found" until DeckService.findAllByOwner resolves and
 * LobbyPage auto-selects myDecks()[0]. Create/Join both throw synchronously
 * ("Debe seleccionar un mazo válido...") if clicked before that happens.
 */
async function waitForDeckToLoad(page: Page): Promise<void> {
  const deckTrigger = page.getByRole('button', { name: 'Deck' });
  await expect(deckTrigger).not.toContainText('No decks found', { timeout: 15_000 });
}

/**
 * Clicks "Toggle Ready" and confirms the player's own row in the "Current Room"
 * list actually flips away from "NOT READY". toggleReady() silently no-ops if
 * LobbyPage's currentRoom()/connectionState() haven't both settled yet (a race
 * right after create/join), so a single fire-and-forget click isn't reliable —
 * retry until the visible state confirms the backend call landed.
 *
 * MUST be called only after both players are in the room (match status SETUP).
 * The backend's MatchSetupService.setPlayerReady() throws IllegalStateException
 * if the match is still WAITING (only one player), and that exception isn't
 * mapped in GlobalExceptionHandler — it surfaces as a raw 500, not a clean 4xx.
 */
async function markReadyAndConfirm(page: Page, username: string): Promise<void> {
  // Scoped to the "Current Room" panel specifically — the same username also
  // appears in the "Available Rooms" room-card list, which would otherwise
  // make the <li> locator ambiguous (strict-mode violation).
  const currentRoomPanel = page.getByRole('region', { name: 'Current Room' });
  const myRow = currentRoomPanel.locator('li', { hasText: username });
  await expect(myRow).toBeVisible({ timeout: 15_000 });

  // Both players must be listed (i.e. match status SETUP) before readying up —
  // see the IllegalStateException note above.
  await expect(currentRoomPanel.locator('li')).toHaveCount(2, { timeout: 15_000 });

  await expect(async () => {
    // Marking the second/last player ready makes the backend start the game
    // immediately, and the lobby's redirect effect navigates this page away
    // from /lobby before the next poll/assertion runs — that's success, not
    // a missing element, so treat it as done rather than retrying a torn-down page.
    if (page.url().includes('/game/')) return;
    if (await myRow.getByText('NOT READY').isVisible().catch(() => false)) {
      await page.getByRole('button', { name: 'Toggle Ready' }).click().catch(() => {});
    }
    if (page.url().includes('/game/')) return;
    await expect(myRow).not.toContainText('NOT READY');
  }).toPass({ timeout: 20_000, intervals: [1_000] });
}

export async function createRoom(page: Page, roomName: string): Promise<void> {
  await page.goto('/lobby');
  await waitForDeckToLoad(page);
  await page.locator('input[placeholder="My awesome room"]').fill(roomName);
  await page.getByRole('button', { name: 'Create Room' }).click();
}

/**
 * Joins the host's room specifically (matched by the host's username, since the
 * room list label is server-derived as "Match of {hostUsername}" — the custom
 * name typed in the create-room form is never sent to the backend). Avoids
 * accidentally joining a stale/orphaned room left over from a previous run.
 */
export async function joinHostRoom(page: Page, hostUsername: string): Promise<void> {
  await page.goto('/lobby');
  await waitForDeckToLoad(page);
  const hostRoomCard = page.locator('article', { hasText: hostUsername });
  await hostRoomCard.getByRole('button', { name: 'Join Room' }).click({ timeout: 15_000 });
}

export async function markReady(page: Page, username: string): Promise<void> {
  await markReadyAndConfirm(page, username);
}

/**
 * Resolves mulligan + selects the Active Pokémon, stopping right before
 * clicking "Confirm". Safe to run for both players concurrently — nothing
 * here touches shared match state yet, only this player's own local hand UI.
 */
export async function selectActivePokemon(page: Page): Promise<void> {
  await expect(page).toHaveURL(/\/game\//, { timeout: 20_000 });

  // The GameState (WAITING -> MULLIGAN_PENDING/SETUP_PLACEMENT) arrives over the
  // WebSocket asynchronously after navigation, so a one-shot "is the mulligan
  // modal visible right now?" check races the network. Poll every state the
  // setup-arena can be in and react until placement instructions show up.
  const placementInstructions = page.getByText('Choose one Basic Pokémon as your');
  const revealHandButton = page.getByRole('button', { name: 'Reveal Hand, Shuffle and Draw New Hand' });
  const keepHandButton = page.getByRole('button', { name: 'Keep Current Hand and Close' });
  const closeAndContinueButton = page.getByRole('button', { name: 'Close and Continue' });

  await expect(async () => {
    if (await revealHandButton.isVisible().catch(() => false)) {
      await revealHandButton.click().catch(() => {});
    } else if (await keepHandButton.isVisible().catch(() => false)) {
      await keepHandButton.click().catch(() => {});
    } else if (await closeAndContinueButton.isVisible().catch(() => false)) {
      await closeAndContinueButton.click().catch(() => {});
    }
    await expect(placementInstructions).toBeVisible({ timeout: 2_000 });
  }).toPass({ timeout: 30_000, intervals: [1_000] });

  // The hand's card list re-renders from fresh GameState pushes while setup is
  // in progress, which can detach a card's DOM node between picking it and
  // clicking its "Active" button (a stale-element race). Do it as a single
  // action — no separate "select card" step first, the overlay buttons are
  // clickable without it — and retry the whole pick+click atomically if the
  // element goes stale mid-click.
  const confirmButton = page.getByRole('button', { name: 'Confirm Pokémon & Deal Prizes' });
  await expect(async () => {
    // Idempotent: only attempt the click if no Active is set yet (Confirm still
    // disabled). Necessary because a click can dispatch successfully and still
    // throw (stale element after the hand re-renders) — retrying unconditionally
    // would then try to activate a second card, whose button is correctly
    // disabled, and loop forever even though placement already succeeded.
    if (!(await confirmButton.isEnabled().catch(() => false))) {
      const card = page.locator('article.cursor-pointer').first();
      await card.getByRole('button', { name: 'Active', exact: true }).click({ timeout: 3_000 });
    }
    await expect(confirmButton).toBeEnabled({ timeout: 2_000 });
  }).toPass({ timeout: 20_000, intervals: [1_000] });
}

/**
 * Clicks "Confirm Pokémon & Deal Prizes", committing this player's placement
 * to the shared match GameState server-side.
 *
 * Safe to call concurrently for both players: if both confirmations race the
 * optimistic lock on the match row, the loser gets a 409 on its private error
 * queue and ActionService retries it once automatically against the
 * now-updated snapshot (see action.service.ts / websocket.service.ts).
 */
export async function clickConfirmPlacement(page: Page): Promise<void> {
  await page.getByRole('button', { name: 'Confirm Pokémon & Deal Prizes' }).click();
}

/**
 * Waits for "Start Pokémon Battle!" (visible once BOTH players confirmed
 * placement) and clicks through it plus the coin-flip "Continue" screen.
 * Safe to call concurrently for both players.
 */
export async function startBattleAfterPlacement(page: Page): Promise<void> {
  const startBattleButton = page.getByRole('button', { name: 'Start Pokémon Battle!' });
  await expect(startBattleButton).toBeVisible({ timeout: 30_000 });
  await startBattleButton.click();

  // The coin-flip result arrives via a separate WS push that can land slightly
  // after this click, so poll for "Continue" instead of a one-shot check —
  // otherwise a player can get stuck on the coin-flip overlay forever.
  // "Opponent's Field" is present for both players regardless of whose turn it
  // is (the turn-control buttons only render for the active player), so it's
  // a safe generic marker that the coin-flip overlay is gone.
  const continueButton = page.getByRole('button', { name: 'Continue', exact: true });
  const battleArenaControl = page.getByRole('region', { name: "Opponent's Field" });
  await expect(async () => {
    if (await continueButton.isVisible().catch(() => false)) {
      await continueButton.click().catch(() => {});
    }
    await expect(battleArenaControl).toBeVisible({ timeout: 2_000 });
  }).toPass({ timeout: 20_000, intervals: [1_000] });
}
