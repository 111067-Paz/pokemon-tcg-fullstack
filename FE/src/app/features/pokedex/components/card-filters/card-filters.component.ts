import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, inject, output } from '@angular/core';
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
  //  readonly stages: string[] = ['Basic', 'Stage 1', 'Stage 2', 'EX', 'Mega']; con megas y ex Opcional
  readonly stages: string[] = ['Basic', 'Stage 1', 'Stage 2'];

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
  }
}
