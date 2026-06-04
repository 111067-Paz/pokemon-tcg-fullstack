import { ChangeDetectionStrategy, Component, inject, signal, computed, resource, linkedSignal } from '@angular/core';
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
  imports: [CardFiltersComponent, ModalComponent, CardItemComponent, CardDetailComponent],
  templateUrl: './deck-builder.html',
  styleUrl: './deck-builder.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckBuilderComponent {
  private readonly deckService = inject(DeckService);
  private readonly authService = inject(AuthService);
  private readonly cardService = inject(CardService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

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
  readonly isValidating = signal(false);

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

  readonly aceSpecCount = computed(() => {
    return this.editableCards()
      .filter((c: EditableDeckCard) => c.subtypes.some((s: string) => s.toLowerCase().replace(/[^a-z]/g, '') === 'acespec'))
      .reduce((sum: number, card: EditableDeckCard) => sum + card.quantity, 0);
  });

  readonly basicPokemonCount = computed(() => {
    return this.editableCards()
      .filter((c: EditableDeckCard) => c.supertype === 'POKEMON' && c.subtypes.some((s: string) => s.toLowerCase() === 'basic'))
      .reduce((sum: number, card: EditableDeckCard) => sum + card.quantity, 0);
  });

  constructor() {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.deckId.set(Number(idParam));
    }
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
   * Enforces rules (e.g. max 4 copies per card except basic energy).
   */
  addCard(card: Card): void {
    this.editableCards.update((cards: EditableDeckCard[]) => {
      const existingIndex = cards.findIndex(c => c.cardApiId === card.id || c.cardApiId === card.apiId);

      // Verification of rules in the frontend
      if (existingIndex > -1) {
        const existing = cards[existingIndex];
        const isBasicEnergy = card.supertype === 'ENERGY' && card.subtypes.some((s: string) => s.toLowerCase() === 'basic');

        // Max 4 copies rule (except basic energy)
        if (existing.quantity >= 4 && !isBasicEnergy) {
          alert(`¡Límite alcanzado! No puedes agregar más de 4 copias de "${card.name}" en tu mazo.`);
          return cards;
        }

        existing.quantity += 1;
        return [...cards];
      } else {
        // Check Ace Spec card count rule (max 1 Ace Spec card in the deck)
        const isAceSpec = card.subtypes.some((s: string) => s.toLowerCase().replace(/[^a-z]/g, '') === 'acespec');
        if (isAceSpec) {
          const currentAceSpecs = cards.filter(c => c.subtypes.some(s => s.toLowerCase().replace(/[^a-z]/g, '') === 'acespec'))
                                       .reduce((sum: number, c: EditableDeckCard) => sum + c.quantity, 0);
          if (currentAceSpecs >= 1) {
            alert('¡Regla Ace Spec! Tu mazo solo puede contener como máximo 1 carta de tipo Ace Spec.');
            return cards;
          }
        }

        return [...cards, {
          cardApiId: card.id || card.apiId || '',
          cardName: card.name,
          imageUrlSmall: card.imageUrlSmall,
          supertype: card.supertype,
          subtypes: card.subtypes || [],
          quantity: 1
        }];
      }
    });

    // Reset validation state since deck changed
    this.isValidated.set(false);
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

    // Reset validation state since deck changed
    this.isValidated.set(false);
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
   * Saves the current deck cards to the database.
   */
  async onSaveClick(): Promise<void> {
    const owner = this.ownerId();
    const id = this.deckId();
    const originalDeck = this.deckResource.value();
    if (!owner || !id || !originalDeck) return;

    this.isSaving.set(true);

    const cardsPayload: DeckCardRequest[] = this.editableCards().map((c: EditableDeckCard) => ({
      cardApiId: c.cardApiId,
      cardName: c.cardName,
      quantity: c.quantity
    }));

    try {
      await firstValueFrom(
        this.deckService.update(id, owner, {
          name: originalDeck.name,
          description: originalDeck.description,
          cards: cardsPayload
        })
      );
      this.isSaving.set(false);
      alert('¡Mazo guardado correctamente!');
      this.deckResource.reload(); // Reload resource
    } catch (err) {
      console.error('Error saving deck:', err);
      this.isSaving.set(false);
      alert('No se pudo guardar el mazo. Verifique las reglas del juego.');
    }
  }

  /**
   * Triggers the backend validation process using Member 3's API validation.
   */
  async onValidateClick(): Promise<void> {
    const id = this.deckId();
    if (!id) return;

    this.isValidating.set(true);
    try {
      const result = await firstValueFrom(this.deckService.validate(id));
      this.validationErrors.set(result.errors || []);
      this.isValidated.set(true);
      this.isValidating.set(false);
    } catch (err) {
      console.error('Error validating deck:', err);
      this.isValidating.set(false);
      alert('No se pudo realizar la validación del mazo con el servidor.');
    }
  }
}
