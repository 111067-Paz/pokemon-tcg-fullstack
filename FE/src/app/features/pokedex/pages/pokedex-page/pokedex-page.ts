import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, ViewChild } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CardService } from '../../data-access/card.service';
import { CardFiltersComponent } from '../../components/card-filters/card-filters.component';
import { CardListComponent } from '../../components/card-list/card-list.component';
import { CardDetailComponent } from '../../components/card-detail/card-detail.component';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { Card, CardFilters } from '../../domain/card.model';
import { Location } from '@angular/common';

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
  // 1. Dependency Injections
  private readonly cardService = inject(CardService);
  private readonly location = inject(Location);

  // 2. ViewChild / ViewChildren references
  @ViewChild(CardFiltersComponent) cardFiltersComponent?: CardFiltersComponent;

  // 3. State & Signals (internal state)
  readonly filters = signal<CardFilters>({ name: '', supertype: '', type: '', stage: '' });

  // Reactive signal to determine if the "Back to Top" button should be displayed
  readonly showScrollToTop = signal(false);
  readonly selectedCard = signal<Card | null>(null);

  // 4. Computed Signals & Resources
  readonly hasActiveFilters = computed(() => {
    const f = this.filters();
    return !!(f.name || f.supertype || f.type || f.stage);
  });

  readonly isModalOpen = computed(() => this.selectedCard() !== null);

  readonly cardsResource = resource({
    params: () => this.filters(),
    loader: ({ params }) => firstValueFrom(this.cardService.getCards(params))
  });

  // 5. Constructor
  constructor() {
    // Lock/unlock body scroll reactively when opening/closing the modal
    effect(() => {
      if (this.isModalOpen()) {
        document.body.style.overflow = 'hidden';
      } else {
        document.body.style.overflow = '';
      }
    });
  }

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

  goBack(): void {
    this.location.back();
  }
}
