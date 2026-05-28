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
  // Inputs basados en Signals
  readonly cards = input.required<Card[]>();

  // Outputs basados en Signals
  readonly cardSelected = output<Card>();

  onViewCardDetails(card: Card): void {
    this.cardSelected.emit(card);
  }
}
