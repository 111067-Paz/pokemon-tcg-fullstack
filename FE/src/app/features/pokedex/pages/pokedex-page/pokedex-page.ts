import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, ViewChild, OnDestroy, NgZone, ElementRef } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CardService } from '../../data-access/card.service';
import { CardFiltersComponent } from '../../components/card-filters/card-filters.component';
import { CardListComponent } from '../../components/card-list/card-list.component';
import { CardDetailComponent } from '../../components/card-detail/card-detail.component';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { Card, CardFilters } from '../../domain/card.model';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-pokedex-page',
  standalone: true,
  imports: [
    CardFiltersComponent,
    CardListComponent,
    CardDetailComponent,
    ModalComponent,
    TranslatePipe
  ],
  templateUrl: './pokedex-page.html',
  styleUrl: './pokedex-page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    'class': 'block w-full'
  }
})
export class PokedexPage implements OnDestroy {
  private readonly cardService = inject(CardService);
  private readonly ngZone = inject(NgZone);
  private readonly scrollListener = () => this.onWindowScroll();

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

  private readonly elementRef = inject(ElementRef);
  private readonly originalOverflows = new Map<HTMLElement, string>();
  private originalBodyOverflow = '';
  private originalHtmlOverflow = '';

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
}
