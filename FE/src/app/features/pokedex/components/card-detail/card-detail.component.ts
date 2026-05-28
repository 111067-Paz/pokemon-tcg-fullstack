import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { Card } from '../../domain/card.model';

@Component({
  selector: 'app-card-detail',
  standalone: true,
  templateUrl: './card-detail.component.html',
  styleUrl: './card-detail.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardDetailComponent {
  // Inputs basados en Signals
  readonly card = input.required<Card>();
}
