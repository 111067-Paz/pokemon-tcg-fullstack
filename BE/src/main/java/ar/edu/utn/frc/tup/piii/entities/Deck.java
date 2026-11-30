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

    // Optional deck description
    @Column(length = 500)
    private String description;

    // Deck owner (FK to users)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_decks_owner"))
    private User owner;

    // Persisted deck cards; during a match, PlayerState expands this list into an ArrayDeque.
    @OneToMany(mappedBy = "deck", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private List<DeckCard> cards = new ArrayList<>();

    // Convenience constructor used by DeckServiceImpl when creating a new Deck
    public Deck(String name, String description, User owner) {
        this.name = name;
        this.description = description;
        this.owner = owner;
    }

    // Updated by DeckValidatorService after deck validation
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