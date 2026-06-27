import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { NgOptimizedImage } from '@angular/common';
import { Card } from '../../domain/card.model';
import { TranslatePipe } from '../../../../shared/pipes/translate.pipe';

@Component({
  selector: 'app-card-detail',
  standalone: true,
  imports: [NgOptimizedImage, TranslatePipe],
  templateUrl: './card-detail.component.html',
  styleUrl: './card-detail.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CardDetailComponent {
  // Signal-based inputs
  readonly card = input.required<Card>();

  /**
   * Señal computada para resolver la descripción/efecto de la carta de forma unificada.
   * Inyecta descripciones estáticas en el Frontend para Energías Especiales de XY1 sin tocar el backend.
   */
  readonly displayEffectText = computed<string | null>(() => {
    const cardData = this.card();

    if (cardData.effectText) {
      return cardData.effectText;
    }

    if (cardData.supertype === 'ENERGY') {
      if (cardData.name === 'Double Colorless Energy') {
        return 'Double Colorless Energy provides 2 Colorless Energy (C) at once. (Does not count as a Basic Energy).';
      }
      if (cardData.name === 'Rainbow Energy') {
        return 'This card provides Energy of any type, but only 1 Energy at a time. (Does not count as a Basic Energy). When you attach this card from your hand to 1 of your Pokémon, put 1 damage counter (10 damage) on that Pokémon.';
      }
    }

    return null;
  });
}
