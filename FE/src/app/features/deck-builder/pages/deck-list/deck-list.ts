import { ChangeDetectionStrategy, Component, inject, signal, computed, resource } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../../../core/services/auth.service';
import { DeckService, DeckSummaryDTO } from '../../../../core/services/deck.service';
import { ModalComponent } from '../../../../shared/components/modal/modal';
import { AlertService } from '../../../../core/services/alert.service';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-deck-list',
  standalone: true,
  imports: [ModalComponent, TranslatePipe],
  templateUrl: './deck-list.html',
  styleUrl: './deck-list.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DeckListComponent {
  readonly authService = inject(AuthService);
  private readonly deckService = inject(DeckService);
  private readonly router = inject(Router);
  private readonly alertService = inject(AlertService);

  // Active player info
  readonly player = computed(() => this.authService.currentPlayer());
  readonly ownerId = computed(() => this.player()?.userId);

  // Modal control signals
  readonly isCreateModalOpen = signal(false);
  readonly newDeckName = signal('');
  readonly newDeckDesc = signal('');
  readonly isCreating = signal(false);

  // Delete modal signals
  readonly isDeleteModalOpen = signal(false);
  readonly deckIdToDelete = signal<number | null>(null);
  readonly deckNameToDelete = signal<string>('');
  readonly isDeleting = signal(false);
  readonly deleteError = signal<string | null>(null);

  // Load decks reactively using the new Angular Resource API
  readonly decksResource = resource({
    params: () => this.ownerId(),
    loader: async ({ params: id }) => {
      if (!id) return [];
      try {
        return await firstValueFrom(this.deckService.findAllByOwner(id));
      } catch (err) {
        console.error('Error loading decks:', err);
        return [];
      }
    }
  });

  // Helper signal to determine if loading
  readonly isLoading = computed(() => this.decksResource.isLoading());

  onCreateDeckClick(): void {
    this.newDeckName.set('');
    this.newDeckDesc.set('');
    this.isCreateModalOpen.set(true);
  }

  onCloseCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  onDeckNameInput(value: string): void {
    this.newDeckName.set(value);
  }

  onDeckDescInput(value: string): void {
    this.newDeckDesc.set(value);
  }

  async handleCreateDeck(): Promise<void> {
    const owner = this.ownerId();
    const name = this.newDeckName().trim();
    if (!owner || !name) return;

    this.isCreating.set(true);
    try {
      const newDeck = await firstValueFrom(
        this.deckService.create(owner, {
          name,
          description: this.newDeckDesc().trim(),
          cards: []
        })
      );
      this.isCreateModalOpen.set(false);
      this.isCreating.set(false);
      // Navigate to the editor for the newly created empty deck
      this.router.navigate(['/decks', newDeck.id]);
    } catch (err) {
      console.error('Error creating deck:', err);
      this.isCreating.set(false);
      this.alertService.showError('Could not create deck. Please try again.', 'DECK CREATION FAILED');
    }
  }

  handleDeleteDeck(deck: DeckSummaryDTO, event: Event): void {
    // Prevent navigating to the editor when clicking delete
    event.stopPropagation();
    this.deckIdToDelete.set(deck.id);
    this.deckNameToDelete.set(deck.name);
    this.deleteError.set(null);
    this.isDeleteModalOpen.set(true);
  }

  onCloseDeleteModal(): void {
    this.isDeleteModalOpen.set(false);
    this.deckIdToDelete.set(null);
    this.deckNameToDelete.set('');
    this.deleteError.set(null);
  }

  async confirmDeleteDeck(): Promise<void> {
    const deckId = this.deckIdToDelete();
    const owner = this.ownerId();
    if (!deckId || !owner) return;

    this.isDeleting.set(true);
    this.deleteError.set(null);

    try {
      await firstValueFrom(this.deckService.delete(deckId, owner));
      this.decksResource.reload();
      this.isDeleteModalOpen.set(false);
      this.deckIdToDelete.set(null);
      this.deckNameToDelete.set('');
    } catch (err) {
      console.error('Error deleting deck:', err);
      this.deleteError.set('Could not delete the deck. Please try again.');
    } finally {
      this.isDeleting.set(false);
    }
  }

  onDeckClick(deckId: number): void {
    this.router.navigate(['/decks', deckId]);
  }

  onLogoutClick(): void {
    this.authService.logout();
    this.router.navigate(['/home']);
  }
}
