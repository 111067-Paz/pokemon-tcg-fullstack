import { ChangeDetectionStrategy, Component, DestroyRef, ElementRef, Input, OnInit, QueryList, ViewChild, ViewChildren, inject, output, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { NgClass } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { CardFilters } from '../../domain/card.model';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-card-filters',
  standalone: true,
  imports: [ReactiveFormsModule, NgClass, TranslatePipe],
  templateUrl: './card-filters.component.html',
  styleUrl: './card-filters.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)'
  }
})
export class CardFiltersComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);

  @Input() totalCards = 0;

  // Signal-based outputs
  readonly filtersChanged = output<CardFilters>();

  // Reactive signals to control the opening of Custom Dropdowns
  readonly isSupertypeDropdownOpen = signal<boolean>(false);
  readonly isEnergyDropdownOpen = signal<boolean>(false);
  readonly isStageDropdownOpen = signal<boolean>(false);

  // Focused option index for keyboard navigation in each dropdown
  readonly focusedSupertypeIndex = signal<number>(-1);
  readonly focusedEnergyIndex = signal<number>(-1);
  readonly focusedStageIndex = signal<number>(-1);

  // References to the option buttons within each dropdown
  @ViewChildren('supertypeOption') supertypeOptions!: QueryList<ElementRef<HTMLButtonElement>>;
  @ViewChildren('energyOption') energyOptions!: QueryList<ElementRef<HTMLButtonElement>>;
  @ViewChildren('stageOption') stageOptions!: QueryList<ElementRef<HTMLButtonElement>>;

  // References to the trigger buttons, used to restore focus when a dropdown closes
  @ViewChild('supertypeTrigger') supertypeTrigger!: ElementRef<HTMLButtonElement>;
  @ViewChild('energyTrigger') energyTrigger!: ElementRef<HTMLButtonElement>;
  @ViewChild('stageTrigger') stageTrigger!: ElementRef<HTMLButtonElement>;

  // Reactive Form definition
  readonly filterForm = new FormGroup({
    name: new FormControl('', { nonNullable: true }),
    supertype: new FormControl('', { nonNullable: true }),
    type: new FormControl('', { nonNullable: true }),
    stage: new FormControl('', { nonNullable: true })
  });

  // Supported Supertypes list
  readonly supertypes = [
    { label: 'Pokémon', value: 'POKEMON' },
    { label: 'Trainer', value: 'TRAINER' },
    { label: 'Energy', value: 'ENERGY' }
  ];

  // Supported energy types list for the XY1 set
  readonly energyTypes: string[] = [
    'Colorless', 'Darkness', 'Dragon', 'Fairy', 'Fighting',
    'Fire', 'Grass', 'Lightning', 'Metal', 'Psychic', 'Water'
  ];

  // Supported stages list
  readonly stages: string[] = ['Basic', 'Stage 1', 'Stage 2', 'EX', 'Mega'];

  ngOnInit(): void {
    // Reactive listener with debounce to avoid saturating the server with HTTP requests
    this.filterForm.valueChanges.pipe(
      debounceTime(300),
      distinctUntilChanged((prev, curr) => JSON.stringify(prev) === JSON.stringify(curr)),
      takeUntilDestroyed(this.destroyRef) // Infinite subscription cleanup
    ).subscribe(values => {
      this.filtersChanged.emit(values as CardFilters);
    });
  }

  resetFilters(): void {
    this.filterForm.reset();
    this.closeAllDropdowns();
  }

  toggleSupertypeDropdown(): void {
    if (this.isSupertypeDropdownOpen()) {
      this.closeSupertypeDropdown();
      return;
    }
    this.closeAllDropdowns();
    this.isSupertypeDropdownOpen.set(true);
    this.focusedSupertypeIndex.set(0);
    requestAnimationFrame(() => this.focusSupertypeOption(0));
  }

  toggleEnergyDropdown(): void {
    if (this.isEnergyDropdownOpen()) {
      this.closeEnergyDropdown();
      return;
    }
    this.closeAllDropdowns();
    this.isEnergyDropdownOpen.set(true);
    this.focusedEnergyIndex.set(0);
    requestAnimationFrame(() => this.focusEnergyOption(0));
  }

  toggleStageDropdown(): void {
    if (this.isStageDropdownOpen()) {
      this.closeStageDropdown();
      return;
    }
    this.closeAllDropdowns();
    this.isStageDropdownOpen.set(true);
    this.focusedStageIndex.set(0);
    requestAnimationFrame(() => this.focusStageOption(0));
  }

  // Closes the dropdown and returns focus to its trigger button, as required by the
  // WAI-ARIA Collapsible Listbox pattern (focus must never be lost when the popup unmounts).
  closeSupertypeDropdown(): void {
    const wasOpen = this.isSupertypeDropdownOpen();
    this.isSupertypeDropdownOpen.set(false);
    this.focusedSupertypeIndex.set(-1);
    if (wasOpen) {
      this.supertypeTrigger?.nativeElement.focus();
    }
  }

  closeEnergyDropdown(): void {
    const wasOpen = this.isEnergyDropdownOpen();
    this.isEnergyDropdownOpen.set(false);
    this.focusedEnergyIndex.set(-1);
    if (wasOpen) {
      this.energyTrigger?.nativeElement.focus();
    }
  }

  closeStageDropdown(): void {
    const wasOpen = this.isStageDropdownOpen();
    this.isStageDropdownOpen.set(false);
    this.focusedStageIndex.set(-1);
    if (wasOpen) {
      this.stageTrigger?.nativeElement.focus();
    }
  }

  // Closes every dropdown without restoring focus to any trigger. Used when opening a
  // different dropdown (mutual exclusivity) and when clicking outside (onDocumentClick),
  // where stealing focus back would fight the user's own action.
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
    this.closeSupertypeDropdown();
  }

  selectEnergy(type: string): void {
    this.filterForm.patchValue({ type });
    this.closeEnergyDropdown();
  }

  selectStage(stage: string): void {
    this.filterForm.patchValue({ stage });
    this.closeStageDropdown();
  }

  // --- Keyboard navigation in dropdowns (WCAG WAI-ARIA Listbox Pattern) ---

  onSupertypeKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.supertypes.length + 1, // +1 for the "Any Card" option
      this.focusedSupertypeIndex,
      (i) => this.focusSupertypeOption(i),
      () => this.closeSupertypeDropdown()
    );
  }

  onEnergyKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.energyTypes.length + 1,
      this.focusedEnergyIndex,
      (i) => this.focusEnergyOption(i),
      () => this.closeEnergyDropdown()
    );
  }

  onStageKeydown(event: KeyboardEvent): void {
    this.handleDropdownKeydown(
      event,
      this.stages.length + 1,
      this.focusedStageIndex,
      (i) => this.focusStageOption(i),
      () => this.closeStageDropdown()
    );
  }

  // Closes floating menus if the user clicks anywhere else in the document
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    // If the click was not inside the respective dropdown container, close it
    if (!target.closest('.custom-select-container')) {
      this.closeAllDropdowns();
    }
  }

  // --- Private helpers ---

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
