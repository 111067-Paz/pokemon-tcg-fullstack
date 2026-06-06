import { ChangeDetectionStrategy, Component, DestroyRef, ElementRef, HostListener, Input, OnInit, QueryList, ViewChildren, inject, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { NgClass } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { CardFilters } from '../../domain/card.model';

@Component({
  selector: 'app-card-filters',
  standalone: true,
  imports: [ReactiveFormsModule, NgClass],
  templateUrl: './card-filters.component.html',
  styleUrl: './card-filters.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardFiltersComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);

  @Input() totalCards = 0;

  // Output basado en Signals
  readonly filtersChanged = output<CardFilters>();

  // Señales reactivas para controlar la apertura de los Custom Dropdowns
  readonly isSupertypeDropdownOpen = signal<boolean>(false);
  readonly isEnergyDropdownOpen = signal<boolean>(false);
  readonly isStageDropdownOpen = signal<boolean>(false);

  // Índice de opción enfocada para navegación por teclado en cada dropdown
  readonly focusedSupertypeIndex = signal<number>(-1);
  readonly focusedEnergyIndex = signal<number>(-1);
  readonly focusedStageIndex = signal<number>(-1);

  // Referencias a los botones de opciones dentro de cada dropdown
  @ViewChildren('supertypeOption') supertypeOptions!: QueryList<ElementRef<HTMLButtonElement>>;
  @ViewChildren('energyOption') energyOptions!: QueryList<ElementRef<HTMLButtonElement>>;
  @ViewChildren('stageOption') stageOptions!: QueryList<ElementRef<HTMLButtonElement>>;

  // Definición de Formulario Reactivo
  readonly filterForm = new FormGroup({
    name: new FormControl('', { nonNullable: true }),
    supertype: new FormControl('', { nonNullable: true }),
    type: new FormControl('', { nonNullable: true }),
    stage: new FormControl('', { nonNullable: true })
  });

  // Lista de Supertipos soportados
  readonly supertypes = [
    { label: 'Pokémon', value: 'POKEMON' },
    { label: 'Trainer', value: 'TRAINER' },
    { label: 'Energy', value: 'ENERGY' }
  ];

  // Lista de energías soportada por el set XY1
  readonly energyTypes: string[] = [
    'Colorless', 'Darkness', 'Dragon', 'Fairy', 'Fighting',
    'Fire', 'Grass', 'Lightning', 'Metal', 'Psychic', 'Water'
  ];

  // Lista de Stages soportados
  readonly stages: string[] = ['Basic', 'Stage 1', 'Stage 2', 'EX', 'Mega'];

  ngOnInit(): void {
    // Escucha reactiva con debounce para evitar saturar de peticiones HTTP al servidor
    this.filterForm.valueChanges.pipe(
      debounceTime(300),
      distinctUntilChanged((prev, curr) => JSON.stringify(prev) === JSON.stringify(curr)),
      takeUntilDestroyed(this.destroyRef) // Limpieza de suscripción infinita (Páginas 74-75)
    ).subscribe(values => {
      this.filtersChanged.emit(values as CardFilters);
    });
  }

  resetFilters(): void {
    this.filterForm.reset();
    this.closeAllDropdowns();
  }

  toggleSupertypeDropdown(): void {
    const nextState = !this.isSupertypeDropdownOpen();
    this.closeAllDropdowns();
    this.isSupertypeDropdownOpen.set(nextState);
    if (nextState) {
      this.focusedSupertypeIndex.set(0);
      requestAnimationFrame(() => this.focusSupertypeOption(0));
    }
  }

  toggleEnergyDropdown(): void {
    const nextState = !this.isEnergyDropdownOpen();
    this.closeAllDropdowns();
    this.isEnergyDropdownOpen.set(nextState);
    if (nextState) {
      this.focusedEnergyIndex.set(0);
      requestAnimationFrame(() => this.focusEnergyOption(0));
    }
  }

  toggleStageDropdown(): void {
    const nextState = !this.isStageDropdownOpen();
    this.closeAllDropdowns();
    this.isStageDropdownOpen.set(nextState);
    if (nextState) {
      this.focusedStageIndex.set(0);
      requestAnimationFrame(() => this.focusStageOption(0));
    }
  }

  closeAllDropdowns(): void {
    this.isSupertypeDropdownOpen.set(false);
    this.isEnergyDropdownOpen.set(false);
    this.isStageDropdownOpen.set(false);
    this.focusedSupertypeIndex.set(-1);
    this.focusedEnergyIndex.set(-1);
    this.focusedStageIndex.set(-1);
  }

  selectSupertype(supertype: string): void {
    this.filterForm.patchValue({ supertype });
    this.isSupertypeDropdownOpen.set(false);
  }

  selectEnergy(type: string): void {
    this.filterForm.patchValue({ type });
    this.isEnergyDropdownOpen.set(false);
  }

  selectStage(stage: string): void {
    this.filterForm.patchValue({ stage });
    this.isStageDropdownOpen.set(false);
  }

  // --- Navegación por teclado en dropdowns (WCAG WAI-ARIA Listbox Pattern) ---

  onSupertypeKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.supertypes.length + 1, // +1 por la opción "Cualquier Carta"
      this.focusedSupertypeIndex,
      (i) => this.focusSupertypeOption(i),
      () => this.isSupertypeDropdownOpen.set(false)
    );
  }

  onEnergyKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.energyTypes.length + 1,
      this.focusedEnergyIndex,
      (i) => this.focusEnergyOption(i),
      () => this.isEnergyDropdownOpen.set(false)
    );
  }

  onStageKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.stages.length + 1,
      this.focusedStageIndex,
      (i) => this.focusStageOption(i),
      () => this.isStageDropdownOpen.set(false)
    );
  }

  // Cierra los menús flotantes si el usuario hace clic en cualquier otra parte del documento
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    // Si el clic no fue dentro del contenedor del dropdown respectivo, cerrarlo
    if (!target.closest('.custom-select-container')) {
      this.closeAllDropdowns();
    }
  }

  // --- Helpers privados ---

  private handleDropdownKeydown(
    event: KeyboardEvent,
    totalOptions: number,
    focusedIndex: ReturnType<typeof signal<number>>,
    focusFn: (index: number) => void,
    closeFn: () => void
  ): void {
    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        const nextIndex = (focusedIndex() + 1) % totalOptions;
        focusedIndex.set(nextIndex);
        focusFn(nextIndex);
        break;
      case 'ArrowUp':
        event.preventDefault();
        const prevIndex = (focusedIndex() - 1 + totalOptions) % totalOptions;
        focusedIndex.set(prevIndex);
        focusFn(prevIndex);
        break;
      case 'Home':
        event.preventDefault();
        focusedIndex.set(0);
        focusFn(0);
        break;
      case 'End':
        event.preventDefault();
        focusedIndex.set(totalOptions - 1);
        focusFn(totalOptions - 1);
        break;
      case 'Escape':
        event.preventDefault();
        closeFn();
        break;
    }
  }

  private focusSupertypeOption(index: number): void {
    const options = this.supertypeOptions?.toArray();
    if (options && options[index]) {
      options[index].nativeElement.focus();
    }
  }

  private focusEnergyOption(index: number): void {
    const options = this.energyOptions?.toArray();
    if (options && options[index]) {
      options[index].nativeElement.focus();
    }
  }

  private focusStageOption(index: number): void {
    const options = this.stageOptions?.toArray();
    if (options && options[index]) {
      options[index].nativeElement.focus();
    }
  }

  hasActiveFilters(): boolean {
    const name = this.filterForm.get('name')?.value || '';
    const supertype = this.filterForm.get('supertype')?.value || '';
    const type = this.filterForm.get('type')?.value || '';
    const stage = this.filterForm.get('stage')?.value || '';
    return !!(name || supertype || type || stage);
  }
}
