import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { DeckBuilderComponent, EditableDeckCard } from './deck-builder';
import { DeckService } from '../../../../core/services/deck.service';
import { AuthService } from '../../../../core/services/auth.service';
import { CardService } from '../../../pokedex/data-access/card.service';
import { ActivatedRoute, Router } from '@angular/router';
import { signal, WritableSignal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { Card } from '../../../pokedex/domain/card.model';

describe('DeckBuilderComponent', () => {
  let component: DeckBuilderComponent;
  let fixture: ComponentFixture<DeckBuilderComponent>;
  let mockDeckService: any;
  let mockAuthService: any;
  let mockCardService: any;
  let mockActivatedRoute: any;
  let mockRouter: any;

  const mockUser = { userId: 10, username: 'Tomás', email: 'tomas@example.com' };

  // Sample cards for catalog and deck
  const mockBasicPokemonCard: Card = {
    id: 'xy1-1',
    name: 'Chespin',
    supertype: 'POKEMON',
    subtypes: ['Basic'],
    imageUrlSmall: 'chespin.png',
    imageUrlLarge: 'chespin_large.png'
  };

  const mockBasicEnergyCard: Card = {
    id: 'xy1-2',
    name: 'Grass Energy',
    supertype: 'ENERGY',
    subtypes: ['Basic'],
    imageUrlSmall: 'grass.png',
    imageUrlLarge: 'grass_large.png'
  };

  const mockStage1PokemonCard: Card = {
    id: 'xy1-3',
    name: 'Quilladin',
    supertype: 'POKEMON',
    subtypes: ['Stage 1'],
    imageUrlSmall: 'quilladin.png',
    imageUrlLarge: 'quilladin_large.png',
    evolvesFrom: 'Chespin'
  };

  const mockDeckData = {
    id: 1,
    name: 'Starter Deck',
    description: 'My first deck',
    ownerId: 10,
    ownerUsername: 'Tomás',
    totalCards: 2,
    isValid: false,
    cards: [
      {
        id: 101,
        cardApiId: 'xy1-1',
        cardName: 'Chespin',
        imageUrlSmall: 'chespin.png',
        supertype: 'POKEMON',
        subtypes: ['Basic'],
        quantity: 1
      },
      {
        id: 102,
        cardApiId: 'xy1-2',
        cardName: 'Grass Energy',
        imageUrlSmall: 'grass.png',
        supertype: 'ENERGY',
        subtypes: ['Basic'],
        quantity: 1
      }
    ],
    createdAt: '',
    updatedAt: ''
  };

  beforeEach(() => {
    mockAuthService = {
      currentPlayer: signal(mockUser)
    };

    mockDeckService = {
      getByIdForOwner: jasmine.createSpy('getByIdForOwner').and.returnValue(of(mockDeckData)),
      update: jasmine.createSpy('update').and.returnValue(of(mockDeckData)),
      validate: jasmine.createSpy('validate').and.returnValue(of({ valid: true, errors: [] }))
    };

    mockCardService = {
      getCards: jasmine.createSpy('getCards').and.returnValue(of([mockBasicPokemonCard, mockBasicEnergyCard, mockStage1PokemonCard]))
    };

    mockActivatedRoute = {
      snapshot: {
        paramMap: {
          get: (key: string) => '1'
        }
      }
    };

    mockRouter = {
      navigate: jasmine.createSpy('navigate')
    };

    TestBed.configureTestingModule({
      imports: [DeckBuilderComponent],
      providers: [
        { provide: DeckService, useValue: mockDeckService },
        { provide: AuthService, useValue: mockAuthService },
        { provide: CardService, useValue: mockCardService },
        { provide: ActivatedRoute, useValue: mockActivatedRoute },
        { provide: Router, useValue: mockRouter }
      ]
    });

    fixture = TestBed.createComponent(DeckBuilderComponent);
    component = fixture.componentInstance;
  });

  it('should create and load parameters from active route', () => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
    expect(component.deckId()).toBe(1);
    expect(component.ownerId()).toBe(10);
  });

  it('should initialize editableCards and catalog filters correctly', fakeAsync(() => {
    fixture.detectChanges();
    tick(); // Wait for resources to load

    expect(component.editableCards().length).toBe(2);
    expect(component.editableCards()[0].cardApiId).toBe('xy1-1');
    expect(component.editableCards()[0].quantity).toBe(1);
  }));

  describe('Reactive Statistics (computed)', () => {
    it('should compute totalCardsCount correctly', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      expect(component.totalCardsCount()).toBe(2);

      // Increment Chespin quantity
      component.editableCards.update(cards => {
        cards[0].quantity = 4;
        return [...cards];
      });

      expect(component.totalCardsCount()).toBe(5);
    }));

    it('should compute basicPokemonCount correctly', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      expect(component.basicPokemonCount()).toBe(1); // Chespin is basic

      // Add another basic pokemon in editableCards
      component.editableCards.update(cards => [
        ...cards,
        {
          cardApiId: 'xy1-1-another',
          cardName: 'Pikachu',
          imageUrlSmall: '',
          supertype: 'POKEMON',
          subtypes: ['Basic'],
          quantity: 2
        }
      ]);

      expect(component.basicPokemonCount()).toBe(3); // 1 Chespin + 2 Pikachu
    }));

    it('should detect hasUnsavedChanges correctly', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      expect(component.hasUnsavedChanges()).toBeFalse();

      component.addCard(mockBasicPokemonCard); // chespin in deck +1 = 2
      expect(component.hasUnsavedChanges()).toBeTrue();

      component.removeCard('xy1-1'); // chespin count back to 1
      expect(component.hasUnsavedChanges()).toBeFalse();
    }));

    it('should calculate localValidationErrors correctly', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      // Original deck has only 2 cards
      expect(component.localValidationErrors().length).toBe(1);
      expect(component.localValidationErrors()[0]).toContain('must contain exactly 60 cards');

      // Set deck to exactly 60 cards (with 59 grass energy and 1 basic pokemon)
      component.editableCards.set([
        {
          cardApiId: 'xy1-1',
          cardName: 'Chespin',
          imageUrlSmall: '',
          supertype: 'POKEMON',
          subtypes: ['Basic'],
          quantity: 1
        },
        {
          cardApiId: 'xy1-2',
          cardName: 'Grass Energy',
          imageUrlSmall: '',
          supertype: 'ENERGY',
          subtypes: ['Basic'],
          quantity: 59
        }
      ]);

      expect(component.localValidationErrors().length).toBe(0);

      // Violate "At least 1 Basic Pokemon"
      component.editableCards.set([
        {
          cardApiId: 'xy1-2',
          cardName: 'Grass Energy',
          imageUrlSmall: '',
          supertype: 'ENERGY',
          subtypes: ['Basic'],
          quantity: 60
        }
      ]);
      expect(component.localValidationErrors()[0]).toContain('at least 1 Basic Pokémon');

      // Violate "Max 4 copies" (with non-basic energy)
      component.editableCards.set([
        {
          cardApiId: 'xy1-1',
          cardName: 'Chespin',
          imageUrlSmall: '',
          supertype: 'POKEMON',
          subtypes: ['Basic'],
          quantity: 1
        },
        {
          cardApiId: 'xy1-3',
          cardName: 'Quilladin',
          imageUrlSmall: '',
          supertype: 'POKEMON',
          subtypes: ['Stage 1'],
          quantity: 5
        },
        {
          cardApiId: 'xy1-2',
          cardName: 'Grass Energy',
          imageUrlSmall: '',
          supertype: 'ENERGY',
          subtypes: ['Basic'],
          quantity: 54
        }
      ]);
      expect(component.localValidationErrors()[0]).toContain('exceeds the 4-copy limit');
    }));
  });

  describe('addCard and canAddCard', () => {
    it('should determine if a card can be added based on limits', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      // Chespin count = 1. Can add.
      expect(component.canAddCard(mockBasicPokemonCard)).toBeTrue();

      // Max copies reached (Chespin = 4)
      component.editableCards.update(cards => {
        cards[0].quantity = 4;
        return [...cards];
      });
      expect(component.canAddCard(mockBasicPokemonCard)).toBeFalse();

      // Basic energy cards have no copy limit
      expect(component.canAddCard(mockBasicEnergyCard)).toBeTrue();

      // Max total size reached (60 cards)
      component.editableCards.set([
        {
          cardApiId: 'xy1-2',
          cardName: 'Grass Energy',
          imageUrlSmall: '',
          supertype: 'ENERGY',
          subtypes: ['Basic'],
          quantity: 60
        }
      ]);
      expect(component.canAddCard(mockBasicEnergyCard)).toBeFalse();
    }));

    it('should add a new card or increment quantity when addCard is called', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      component.addCard(mockStage1PokemonCard);

      expect(component.editableCards().length).toBe(3);
      expect(component.editableCards()[2].cardApiId).toBe('xy1-3');
      expect(component.editableCards()[2].quantity).toBe(1);

      // Increment Chespin
      component.addCard(mockBasicPokemonCard);
      expect(component.editableCards()[0].quantity).toBe(2);
    }));

    it('should add copied card by extracting details', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      const cardToCopy: EditableDeckCard = {
        cardApiId: 'xy1-3',
        cardName: 'Quilladin',
        imageUrlSmall: 'quilladin.png',
        supertype: 'POKEMON',
        subtypes: ['Stage 1'],
        quantity: 1
      };

      component.addCopiedCard(cardToCopy);

      expect(component.editableCards().length).toBe(3);
      expect(component.editableCards()[2].cardApiId).toBe('xy1-3');
    }));
  });

  describe('removeCard', () => {
    it('should decrement quantity or completely remove the card', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      // Chespin count is 1. Removing it should delete from array.
      component.removeCard('xy1-1');
      expect(component.editableCards().length).toBe(1);
      expect(component.editableCards()[0].cardApiId).toBe('xy1-2');

      // Set Grass Energy count to 3. Removing should decrement it to 2.
      component.editableCards.update(cards => {
        cards[0].quantity = 3;
        return [...cards];
      });
      component.removeCard('xy1-2');
      expect(component.editableCards()[0].quantity).toBe(2);
    }));
  });

  describe('onCancelClick', () => {
    it('should reset changes to original deck state and navigate', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      component.addCard(mockStage1PokemonCard);
      expect(component.editableCards().length).toBe(3);

      component.onCancelClick();

      expect(component.editableCards().length).toBe(2); // back to original 2
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/decks']);
    }));
  });

  describe('onSaveClick', () => {
    it('should update and validate successfully', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      const deckResourceSpy = spyOn((component as any).deckResource, 'reload');

      component.onSaveClick();
      tick();

      expect(mockDeckService.update).toHaveBeenCalled();
      expect(mockDeckService.validate).toHaveBeenCalled();
      expect(component.isValidated()).toBeTrue();
      expect(component.saveSuccess()).toBeTrue();
      expect(component.isSaving()).toBeFalse();
      expect(deckResourceSpy).toHaveBeenCalled();
    }));

    it('should handle errors on save failure', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      mockDeckService.update.and.returnValue(throwError(() => new Error('Error al guardar el mazo: Database timeout')));

      component.onSaveClick();
      tick();

      expect(component.isSaving()).toBeFalse();
      expect(component.saveSuccess()).toBeFalse();
      expect(component.saveError()).toBe('Error al guardar el mazo: Database timeout');
    }));
  });

  describe('Helpers and UI state controls', () => {
    it('should return selected quantity of a card', fakeAsync(() => {
      fixture.detectChanges();
      tick();

      expect(component.getSelectedQuantity(mockBasicPokemonCard)).toBe(1);

      const unselectedCard: Card = { id: 'xy1-99', name: 'Mew', supertype: 'POKEMON', subtypes: ['Basic'], imageUrlSmall: '', imageUrlLarge: '' };
      expect(component.getSelectedQuantity(unselectedCard)).toBe(0);
    }));

    it('should set selectedDetailCard on showCardDetail and clear on closeCardDetail', () => {
      fixture.detectChanges();

      component.showCardDetail(mockBasicPokemonCard);
      expect(component.selectedDetailCard()).toBe(mockBasicPokemonCard);
      expect(component.isDetailModalOpen()).toBeTrue();

      component.closeCardDetail();
      expect(component.selectedDetailCard()).toBeNull();
      expect(component.isDetailModalOpen()).toBeFalse();
    });

    it('should update catalogFilters signal onFiltersChanged', () => {
      fixture.detectChanges();

      const newFilters = { name: 'Pikachu', supertype: 'POKEMON', type: 'Lightning', stage: 'Basic' };
      component.onFiltersChanged(newFilters);

      expect(component.catalogFilters()).toEqual(newFilters);
    });
  });
});
