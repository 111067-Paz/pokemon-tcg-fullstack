import { ChangeDetectionStrategy, Component, inject, signal, computed, resource, linkedSignal, effect, OnDestroy, NgZone, ElementRef } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';
import { DeckService, DeckCardRequest, DeckResponse, DeckValidationResult } from '../../../../core/services/deck.service';
import { CardService } from '../../../pokedex/data-access/card.service';
import { CardFiltersComponent } from '../../../pokedex/components/card-filters/card-filters.component';
import { CardListComponent } from '../../../pokedex/components/card-list/card-list.component';
import { CardItemComponent } from '../../../pokedex/components/card-item/card-item.component';
import { CardDetailComponent } from '../../../pokedex/components/card-detail/card-detail.component';
import { Card, CardFilters } from '../../../pokedex/domain/card.model';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';
import {NgOptimizedImage} from '@angular/common';
export interface EditableDeckCard {
  cardApiId: string;
  cardName: string;
  imageUrlSmall: string;
  supertype: string;
  subtypes: string[];
  quantity: number;
}

@Component({
  selector: 'app-deck-builder',
  standalone: true,
  imports: [CardFiltersComponent, ModalComponent, CardItemComponent, CardDetailComponent, TranslatePipe, NgOptimizedImage],
  templateUrl: './deck-builder.html',
  styleUrl: './deck-builder.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckBuilderComponent implements OnDestroy {
  private readonly deckService = inject(DeckService);
  private readonly authService = inject(AuthService);
  private readonly cardService = inject(CardService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly ngZone = inject(NgZone);
  private readonly elementRef = inject(ElementRef);

  private readonly originalOverflows = new Map<HTMLElement, string>();
  private originalBodyOverflow = '';
  private originalHtmlOverflow = '';

  // Active player info
  readonly player = computed(() => this.authService.currentPlayer());
  readonly ownerId = computed(() => this.player()?.userId);

  // Route parameters
  readonly deckId = signal<number | null>(null);

  // Filters signal for catalog search
  readonly catalogFilters = signal<CardFilters>({ name: '', supertype: '', type: '', stage: '' });

  // Loading catalog cards reactively using resource (using 'params' to match project version)
  readonly catalogCardsResource = resource({
    params: () => this.catalogFilters(),
    loader: ({ params }) => firstValueFrom(this.cardService.getCards(params))
  });

  // Loading the specific deck from the backend (using 'params' to match project version)
  readonly deckResource = resource({
    params: () => ({ id: this.deckId(), ownerId: this.ownerId() }),
    loader: async ({ params }) => {
      if (!params.id || !params.ownerId) return null;
      try {
        return await firstValueFrom(this.deckService.getByIdForOwner(params.id, params.ownerId));
      } catch (err) {
        console.error('Error loading deck:', err);
        return null;
      }
    }
  });

  // WAI-ARIA / state for backend validation
  readonly validationErrors = signal<string[]>([]);
  readonly isValidated = signal(false);
  readonly selectedDetailCard = signal<Card | null>(null);
  readonly isDetailModalOpen = computed(() => this.selectedDetailCard() !== null);
  readonly isSaving = signal(false);
  readonly saveError = signal<string | null>(null);
  readonly saveSuccess = signal<boolean>(false);
  readonly showScrollToTop = signal(false);

  onWindowScroll(): void {
    const scrollContainer = document.querySelector('.scrollable-catalog');
    const scrollOffset = scrollContainer ? scrollContainer.scrollTop : (window.scrollY || document.documentElement.scrollTop || 0);
    this.ngZone.run(() => {
      this.showScrollToTop.set(scrollOffset > 300);
    });
  }

  scrollToTop(): void {
    const scrollContainer = document.querySelector('.scrollable-catalog');
    if (scrollContainer) {
      scrollContainer.scrollTo({
        top: 0,
        behavior: 'smooth'
      });
    } else {
      window.scrollTo({
        top: 0,
        behavior: 'smooth'
      });
    }
  }

  // linkedSignal: Sychronizes with the server-loaded mazo,
  // and enables sychronous cancel/discard changes.
  readonly editableCards = linkedSignal<EditableDeckCard[]>(() => {
    const deck = this.deckResource.value();
    if (!deck || !deck.cards) return [];

    return deck.cards.map(c => ({
      cardApiId: c.cardApiId,
      cardName: c.cardName,
      imageUrlSmall: c.imageUrlSmall,
      supertype: c.supertype,
      subtypes: c.subtypes || [],
      quantity: c.quantity
    }));
  });

  // Reactive computed stats for real-time validation feedback in the UI
  readonly totalCardsCount = computed(() => {
    return this.editableCards().reduce((sum: number, card: EditableDeckCard) => sum + card.quantity, 0);
  });


  readonly basicPokemonCount = computed(() => {
    return this.editableCards()
      .filter((c: EditableDeckCard) => c.supertype === 'POKEMON' && c.subtypes.some((s: string) => s.toLowerCase() === 'basic'))
      .reduce((sum: number, card: EditableDeckCard) => sum + card.quantity, 0);
  });

  // Detect unsaved changes by comparing current cards in memory with saved resource cards
  readonly hasUnsavedChanges = computed(() => {
    const originalDeck = this.deckResource.value();
    if (!originalDeck) return false;
    const originalCards = originalDeck.cards || [];
    const currentCards = this.editableCards();

    if (originalCards.length !== currentCards.length) return true;

    for (const current of currentCards) {
      const original = originalCards.find(c => c.cardApiId === current.cardApiId);
      if (!original || original.quantity !== current.quantity) return true;
    }
    return false;
  });

  // Real-time client-side validation rules
  readonly localValidationErrors = computed<string[]>(() => {
    const errors: string[] = [];
    const cards = this.editableCards();

    // 1. Total count
    const total = this.totalCardsCount();
    if (total !== 60) {
      errors.push(`The deck must contain exactly 60 cards. Current count: ${total}.`);
    }

    // 2. At least one Basic Pokemon
    const basicCount = this.basicPokemonCount();
    if (basicCount < 1) {
      errors.push('The deck must contain at least 1 Basic Pokémon.');
    }


    // 4. Max 4 copies by card name (excluding Basic Energy)
    const countsByName: { [name: string]: number } = {};
    for (const card of cards) {
      const isBasicEnergy = card.supertype === 'ENERGY' && card.subtypes.some(s => s.toLowerCase() === 'basic');
      if (isBasicEnergy) {
        continue;
      }
      countsByName[card.cardName] = (countsByName[card.cardName] || 0) + card.quantity;
    }

    for (const [name, count] of Object.entries(countsByName)) {
      if (count > 4) {
        errors.push(`Card "${name}" exceeds the 4-copy limit. Current count: ${count}.`);
      }
    }

    return errors;
  });

  // Counts of cards in the deck by card name, to check copy limits
  readonly cardCopiesByName = computed<{ [name: string]: number }>(() => {
    const counts: { [name: string]: number } = {};
    for (const card of this.editableCards()) {
      const isBasicEnergy = card.supertype === 'ENERGY' && card.subtypes.some(s => s.toLowerCase() === 'basic');
      if (isBasicEnergy) continue;
      counts[card.cardName] = (counts[card.cardName] || 0) + card.quantity;
    }
    return counts;
  });


  // Determines if a card can be added (blocks addition if limit reached)
  canAddCard(card: Card | EditableDeckCard): boolean {
    // Check total limit (max 60 cards in the deck)
    if (this.totalCardsCount() >= 60) {
      return false;
    }

    const supertype = card.supertype;
    const subtypes = card.subtypes || [];
    const name = 'cardName' in card ? card.cardName : card.name;

    const isBasicEnergy = supertype === 'ENERGY' && subtypes.some(s => s.toLowerCase() === 'basic');
    if (isBasicEnergy) return true;

    // Check 4 copies limit
    const currentCount = this.cardCopiesByName()[name] || 0;
    if (currentCount >= 4) return false;

    return true;
  }

  /**
   * Returns how many copies of the card are currently selected in the deck.
   */
  getSelectedQuantity(card: Card): number {
    const matched = this.editableCards().find(c => c.cardApiId === card.apiId || c.cardApiId === card.id);
    return matched ? matched.quantity : 0;
  }

  private readonly scrollListener = () => this.onWindowScroll();

  constructor() {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.deckId.set(Number(idParam));
    }
    // Listen to scroll events on document in capture phase
    document.addEventListener('scroll', this.scrollListener, true);

    // Recursively find parent scrolling containers and disable them
    let parent = this.elementRef.nativeElement.parentElement;
    while (parent) {
      const style = window.getComputedStyle(parent);
      if (
        (style.overflow === 'auto' || style.overflowY === 'auto' ||
        style.overflow === 'scroll' || style.overflowY === 'scroll') &&
        !parent.classList.contains('scrollable-catalog')
      ) {
        this.originalOverflows.set(parent, parent.style.overflowY || style.overflowY);
        parent.style.overflowY = 'hidden';
      }
      parent = parent.parentElement;
    }

    // Also disable body and html scrolls
    this.originalBodyOverflow = document.body.style.overflowY;
    document.body.style.overflowY = 'hidden';
    this.originalHtmlOverflow = document.documentElement.style.overflowY;
    document.documentElement.style.overflowY = 'hidden';
  }

  ngOnDestroy(): void {
    document.removeEventListener('scroll', this.scrollListener, true);
    // Restore original scroll overflow configurations on parents
    this.originalOverflows.forEach((originalVal, el) => {
      el.style.overflowY = originalVal;
    });
    this.originalOverflows.clear();
    document.body.style.overflowY = this.originalBodyOverflow;
    document.documentElement.style.overflowY = this.originalHtmlOverflow;
  }

  showCardDetail(card: Card): void {
    this.selectedDetailCard.set(card);
  }

  closeCardDetail(): void {
    this.selectedDetailCard.set(null);
  }

  onFiltersChanged(newFilters: CardFilters): void {
    this.catalogFilters.set(newFilters);
  }

  /**
   * Adds a card from the catalog search list to the current editable deck.
   * Rules are validated reactively in real-time.
   */
  addCard(card: Card): void {
    if (!this.canAddCard(card)) {
      return; // Block addition if copy limit is reached (standard = 4, Ace Spec = 1 overall)
    }

    this.editableCards.update((cards: EditableDeckCard[]) => {
      const existingIndex = cards.findIndex(c => c.cardApiId === card.apiId || c.cardApiId === card.id);

      if (existingIndex > -1) {
        const existing = cards[existingIndex];
        existing.quantity += 1;
        return [...cards];
      } else {
        return [...cards, {
          cardApiId: card.apiId || card.id || '',
          cardName: card.name,
          imageUrlSmall: card.imageUrlSmall,
          supertype: card.supertype,
          subtypes: card.subtypes || [],
          quantity: 1
        }];
      }
    });

    // Reset validation and save states since deck changed
    this.isValidated.set(false);
    this.saveError.set(null);
    this.saveSuccess.set(false);
  }

  /**
   * Helper to add a card from the deck builder's current list (re-adding).
   */
  addCopiedCard(card: EditableDeckCard): void {
    const fullCard: Card = {
      id: card.cardApiId,
      name: card.cardName,
      imageUrlSmall: card.imageUrlSmall,
      imageUrlLarge: card.imageUrlSmall,
      supertype: card.supertype,
      subtypes: card.subtypes
    };
    this.addCard(fullCard);
  }

  /**
   * Decrements quantity of a card in the current editable deck.
   */
  removeCard(cardApiId: string): void {
    this.editableCards.update((cards: EditableDeckCard[]) => {
      const existing = cards.find(c => c.cardApiId === cardApiId);
      if (existing) {
        if (existing.quantity > 1) {
          existing.quantity -= 1;
          return [...cards];
        } else {
          return cards.filter(c => c.cardApiId !== cardApiId);
        }
      }
      return cards;
    });

    // Reset validation and save states since deck changed
    this.isValidated.set(false);
    this.saveError.set(null);
    this.saveSuccess.set(false);
  }

  /**
   * Resets/Discards all changes sychronously using the linkedSignal resetting capability.
   */
  onCancelClick(): void {
    // Calling set on the editableCards signal resets it back to the original source computed value
    const originalDeck = this.deckResource.value();
    this.editableCards.set(
      originalDeck?.cards.map(c => ({
        cardApiId: c.cardApiId,
        cardName: c.cardName,
        imageUrlSmall: c.imageUrlSmall,
        supertype: c.supertype,
        subtypes: c.subtypes || [],
        quantity: c.quantity
      })) ?? []
    );
    this.validationErrors.set([]);
    this.isValidated.set(false);
    this.router.navigate(['/decks']);
  }

  /**
   * Saves the current deck cards to the database and triggers backend validation.
   */
  async onSaveClick(): Promise<void> {
    const owner = this.ownerId();
    const id = this.deckId();
    const originalDeck = this.deckResource.value();
    if (!owner || !id || !originalDeck) return;

    this.isSaving.set(true);
    this.saveError.set(null);
    this.saveSuccess.set(false);

    const cardsPayload: DeckCardRequest[] = this.editableCards().map((c: EditableDeckCard) => ({
      cardApiId: c.cardApiId,
      cardName: c.cardName,
      quantity: c.quantity
    }));

    try {
      // 1. Update the deck on the server
      await firstValueFrom(
        this.deckService.update(id, owner, {
          name: originalDeck.name,
          description: originalDeck.description,
          cards: cardsPayload
        })
      );

      // 2. Validate the deck immediately after saving
      const validationResult = await firstValueFrom(this.deckService.validate(id));
      this.validationErrors.set(validationResult.errors || []);
      this.isValidated.set(true);
      this.isSaving.set(false);

      if (validationResult.valid) {
        this.saveSuccess.set(true);
      } else {
        this.saveSuccess.set(false);
      }

      this.deckResource.reload(); // Reload resource to refresh headers (Válido / Borrador)

      // Redirect to decks view
      await this.router.navigate(['/decks']);
    } catch (err: any) {
      console.error('Error saving or validating deck:', err);
      this.isSaving.set(false);

      // Extract detailed error message from response
      let errMsg = 'Could not save the deck. Please check the game rules.';
      if (err?.message) {
        errMsg = err.message;
      }
      this.saveError.set(errMsg);
    }
  }
}
