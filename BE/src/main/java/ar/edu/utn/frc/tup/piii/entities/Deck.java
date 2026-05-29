package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Deck entity.
 */
@Entity
@Table(name = "decks")
@Getter
@Setter
@NoArgsConstructor
public class Deck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // Descripción opcional del mazo
    @Column(length = 500)
    private String description;

    // Dueño del mazo — FK a users
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_decks_owner"))
    private User owner;

    // ┌─────────────────────────────────────────────────────────────┐
    // │ List<DeckCard> es correcto para persistencia en BD.         │
    // │ El Deque para el mazo en juego vive en Member 5 (tomi)      │
    // │ — PlayerState usa ArrayDeque expandiendo esta lista.        │
    // └─────────────────────────────────────────────────────────────┘
    // Cartas del mazo

    @OneToMany(mappedBy = "deck", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private List<DeckCard> cards = new ArrayList<>();

    // Convenience constructor used by DeckServiceImpl when creating a new Deck
    public Deck(String name, String description, User owner) {
        this.name = name;
        this.description = description;
        this.owner = owner;
    }

    // Member 3 (clari — DeckValidatorService) actualiza este flag
    @Column(name = "is_valid", nullable = false)
    private boolean isValid = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ── Helpers ─────────────────────────────────────────────

    public int totalCards() {
        return cards.stream().mapToInt(DeckCard::getQuantity).sum();
    }

    public DeckCard addCard(Card card, int quantity) {
        DeckCard dc = new DeckCard(this, card, quantity);
        this.cards.add(dc);
        return dc;
    }
}