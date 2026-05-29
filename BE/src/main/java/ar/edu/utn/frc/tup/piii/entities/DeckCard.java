package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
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
@NoArgsConstructor
public class DeckCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_deck_cards_deck"))
    private Deck deck;

    @Column(name = "card_api_id", nullable = false, length = 50)
    private String cardApiId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_api_id", referencedColumnName = "apiId",
            insertable = false, updatable = false)
    private Card card;

    @Column(nullable = false)
    private int quantity;

    public DeckCard(Deck deck, Card card, int quantity) {
        this.deck = deck;
        this.cardApiId = card.getApiId();
        this.card = card;
        this.quantity = quantity;
    }

    public void setDeck(Deck deck) {
        this.deck = deck;
    }

    public void setCard(Card card) {
        this.card = card;
        if (card != null) {
            this.cardApiId = card.getApiId();
        }
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
