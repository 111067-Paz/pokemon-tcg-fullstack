import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { CardItemComponent } from '../card-item/card-item.component';
import { Card } from '../../domain/card.model';

@Component({
  selector: 'app-card-list',
  standalone: true,
  imports: [CardItemComponent],
  templateUrl: './card-list.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardListComponent {
  // Signal-based inputs
  readonly cards = input.required<Card[]>();
  readonly layout = input<'pokedex' | 'compact'>('pokedex');

  // Signal-based outputs
  readonly cardSelected = output<Card>();

  onViewCardDetails(card: Card): void {
    this.cardSelected.emit(card);
  }
}
