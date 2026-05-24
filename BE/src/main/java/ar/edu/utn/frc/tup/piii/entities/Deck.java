package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "decks")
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

    // Member 3 (clari — DeckValidatorService) actualiza este flag
    @Column(name = "is_valid", nullable = false)
    private boolean isValid = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ── Constructors ─────────────────────────────────────────

    protected Deck() {}

    public Deck(String name, String description, User owner) {
        this.name        = name;
        this.description = description;
        this.owner       = owner;
    }

    // ── Helper: total de cartas en el mazo ───────────────────

    public int totalCards() {
        return cards.stream().mapToInt(DeckCard::getQuantity).sum();
    }

    // ── Getters & Setters ────────────────────────────────────

    public Long getId()                       { return id; }
    public String getName()                   { return name; }
    public void setName(String n)             { this.name = n; }
    public String getDescription()            { return description; }
    public void setDescription(String d)      { this.description = d; }
    public User getOwner()                    { return owner; }
    public void setOwner(User o)              { this.owner = o; }
    public List<DeckCard> getCards()          { return cards; }
    public boolean isValid()                  { return isValid; }
    public void setValid(boolean v)           { this.isValid = v; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public LocalDateTime getUpdatedAt()       { return updatedAt; }
}

