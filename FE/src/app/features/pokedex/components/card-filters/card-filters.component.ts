import { ChangeDetectionStrategy, Component, DestroyRef, HostListener, OnInit, inject, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { CardFilters } from '../../domain/card.model';

@Component({
  selector: 'app-card-filters',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './card-filters.component.html',
  styleUrl: './card-filters.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardFiltersComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);

  // Output basado en Signals
  readonly filtersChanged = output<CardFilters>();

  // Señales reactivas para controlar la apertura de los Custom Dropdowns
  readonly isSupertypeDropdownOpen = signal<boolean>(false);
  readonly isEnergyDropdownOpen = signal<boolean>(false);
  readonly isStageDropdownOpen = signal<boolean>(false);

  // Definición de Formulario Reactivo (Páginas 88-92 de la UTN)
  readonly filterForm = new FormGroup({
    name: new FormControl('', { nonNullable: true }),
    supertype: new FormControl('', { nonNullable: true }),
    type: new FormControl('', { nonNullable: true }),
    stage: new FormControl('', { nonNullable: true })
  });

  // Lista de Supertipos soportados
  readonly supertypes = [
    { label: 'Pokémon', value: 'POKEMON' },
    { label: 'Entrenador (Trainer)', value: 'TRAINER' },
    { label: 'Energía (Energy)', value: 'ENERGY' }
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
  }

  toggleEnergyDropdown(): void {
    const nextState = !this.isEnergyDropdownOpen();
    this.closeAllDropdowns();
    this.isEnergyDropdownOpen.set(nextState);
  }

  toggleStageDropdown(): void {
    const nextState = !this.isStageDropdownOpen();
    this.closeAllDropdowns();
    this.isStageDropdownOpen.set(nextState);
  }

  closeAllDropdowns(): void {
    this.isSupertypeDropdownOpen.set(false);
    this.isEnergyDropdownOpen.set(false);
    this.isStageDropdownOpen.set(false);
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

  // Cierra los menús flotantes si el usuario hace clic en cualquier otra parte del documento
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    // Si el clic no fue dentro del contenedor del dropdown respectivo, cerrarlo
    if (!target.closest('.custom-select-container')) {
      this.closeAllDropdowns();
    }
  }
}
