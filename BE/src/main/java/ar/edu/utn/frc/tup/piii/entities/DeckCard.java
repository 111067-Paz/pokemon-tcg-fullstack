package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Deck card join entity.
 */
@Entity
@Table(name = "deck_cards",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_deck_cards_deck_card",
                columnNames = {"deck_id", "card_api_id"}
        ))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DeckCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Mazo al que pertenece esta entrada
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_deck_cards_deck"))
    private Deck deck;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id")
    private Card card;

    // Nombre legible de la carta — útil para respuestas sin join a Card
    @Column(name = "card_name", length = 120)
    private String cardName;

    // Cantidad de copias de esta carta en el mazo (1–4 para no-energía básica)
    @Column(nullable = false)
    private int quantity;
}
