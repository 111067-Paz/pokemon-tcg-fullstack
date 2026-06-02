import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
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
        return 'Double Colorless Energy proporciona 2 Energías Incoloras (C) a la vez. (No cuenta como Energía Básica).';
      }
      if (cardData.name === 'Rainbow Energy') {
        return 'Esta carta proporciona Energía de cualquier tipo, pero solo 1 Energía a la vez. (No cuenta como Energía Básica). Cuando unas esta carta de tu mano a 1 de tus Pokémon, pon 1 contador de daño (10 de daño) en ese Pokémon.';
      }
    }

    return null;
  });
}
