import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { Card } from '../../domain/card.model';

@Component({
  selector: 'app-card-item',
  standalone: true,
  templateUrl: './card-item.component.html',
  styleUrl: './card-item.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardItemComponent {
  // Inputs basados en Signals (Pautas Modernas Angular v21)
  readonly card = input.required<Card>();

  // Outputs basados en Signals
  readonly viewDetails = output<Card>();

  onDetailsClick(): void {
    this.viewDetails.emit(this.card());
  }
}
