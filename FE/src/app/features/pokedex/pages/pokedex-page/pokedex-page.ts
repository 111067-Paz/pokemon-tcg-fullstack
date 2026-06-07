import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, ViewChild } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CardService } from '../../data-access/card.service';
import { CardFiltersComponent } from '../../components/card-filters/card-filters.component';
import { CardListComponent } from '../../components/card-list/card-list.component';
import { CardDetailComponent } from '../../components/card-detail/card-detail.component';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { Card, CardFilters } from '../../domain/card.model';

@Component({
  selector: 'app-pokedex-page',
  standalone: true,
  imports: [
    CardFiltersComponent,
    CardListComponent,
    CardDetailComponent,
    ModalComponent
  ],
  templateUrl: './pokedex-page.html',
  styleUrl: './pokedex-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(window:scroll)': 'onWindowScroll()'
  }
})
export class PokedexPage {
  private readonly cardService = inject(CardService);

  // Reference to the child filters component to perform reactive reset
  @ViewChild(CardFiltersComponent) cardFiltersComponent?: CardFiltersComponent;

  // 1. Signal to store the active search filters
  readonly filters = signal<CardFilters>({ name: '', supertype: '', type: '', stage: '' });

  // Reactive signal to determine if the "Back to Top" button should be displayed
  readonly showScrollToTop = signal(false);

  // Reactive computed signal to check if there are any active search filters
  readonly hasActiveFilters = computed(() => {
    const f = this.filters();
    return !!(f.name || f.supertype || f.type || f.stage);
  });

  constructor() {
    // Reactively block/unblock the main body scroll when opening/closing the modal
    effect(() => {
      if (this.isModalOpen()) {
        document.body.style.overflow = 'hidden';
      } else {
        document.body.style.overflow = '';
      }
    });
  }

  // 2. Signal for the actively selected card (controls the detail modal)
  readonly selectedCard = signal<Card | null>(null);

  // 3. Computed signal for reactive modal visibility
  readonly isModalOpen = computed(() => this.selectedCard() !== null);

  // 4. Angular reactive resource to load cards from the API
  readonly cardsResource = resource({
    params: () => this.filters(),
    loader: ({ params }) => firstValueFrom(this.cardService.getCards(params))
  });

  onFiltersChanged(newFilters: CardFilters): void {
    this.filters.set(newFilters);
  }

  onCardSelected(card: Card): void {
    this.selectedCard.set(card);
  }

  onCloseModal(): void {
    this.selectedCard.set(null);
  }

  resetAllFilters(): void {
    this.cardFiltersComponent?.resetFilters();
  }

  onWindowScroll(): void {
    const scrollOffset = window.scrollY || document.documentElement.scrollTop || 0;
    this.showScrollToTop.set(scrollOffset > 300);
  }

  scrollToTop(): void {
    window.scrollTo({
      top: 0,
      behavior: 'smooth'
    });
  }
}
