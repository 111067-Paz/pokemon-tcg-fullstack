import { ChangeDetectionStrategy, Component, computed, effect, HostListener, inject, resource, signal, ViewChild } from '@angular/core';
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
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class PokedexPage {
  private readonly cardService = inject(CardService);

  // Referencia al componente hijo de filtros para realizar el reset reactivo
  @ViewChild(CardFiltersComponent) cardFiltersComponent?: CardFiltersComponent;

  // 1. Señal para almacenar los filtros activos de búsqueda
  readonly filters = signal<CardFilters>({ name: '', supertype: '', type: '', stage: '' });

  // Señal reactiva para determinar si se debe mostrar el botón "Volver arriba"
  readonly showScrollToTop = signal(false);

  // Señal computada reactiva para determinar si hay algún filtro de búsqueda activo
  readonly hasActiveFilters = computed(() => {
    const f = this.filters();
    return !!(f.name || f.supertype || f.type || f.stage);
  });

  constructor() {
    // Bloquear/desbloquear el scroll del cuerpo principal reactivamente al abrir/cerrar el modal
    effect(() => {
      if (this.isModalOpen()) {
        document.body.style.overflow = 'hidden';
      } else {
        document.body.style.overflow = '';
      }
    });
  }

  // 2. Señal para la carta seleccionada activamente (controla el detalle en modal)
  readonly selectedCard = signal<Card | null>(null);

  // 3. Señal computada para la visibilidad reactiva del modal
  readonly isModalOpen = computed(() => this.selectedCard() !== null);

  // 4. Recurso reactivo de Angular (Páginas 12-13 de la UTN)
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

  @HostListener('window:scroll', [])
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
