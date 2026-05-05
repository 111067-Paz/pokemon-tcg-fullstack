package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "deck_cards",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_deck_cards_deck_card",
                columnNames = {"deck_id", "card_api_id"}
        ))
public class DeckCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Mazo al que pertenece esta entrada
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_deck_cards_deck"))
    private Deck deck;

    /*
     * Almacenamos el ID de la carta tal como viene de pokemontcg.io (ej: "xy1-1").
     * Cuando Member 1 (luciano paz — Card Catalog) implemente la entidad Card y su caché, podrá agregar
     * un @ManyToOne Card aquí o resolverlo mediante CardRepository.
     * Usando el apiId como FK lógica mantenemos el desacoplamiento hasta entonces.
     */
    @Column(name = "card_api_id", nullable = false, length = 50)
    private String cardApiId;

    // Nombre legible de la carta — útil para respuestas sin join a Card
    @Column(name = "card_name", length = 120)
    private String cardName;

    // Cantidad de copias de esta carta en el mazo (1–4 para no-energía básica)
    @Column(nullable = false)
    private int quantity;

    // ── Constructors ─────────────────────────────────────────

    protected DeckCard() {}

    public DeckCard(Deck deck, String cardApiId, String cardName, int quantity) {
        this.deck      = deck;
        this.cardApiId = cardApiId;
        this.cardName  = cardName;
        this.quantity  = quantity;
    }

    // ── Helper ───────────────────────────────────────────────

    public void incrementQuantity(int amount) {
        this.quantity += amount;
    }

    // ── Getters & Setters ────────────────────────────────────

    public Long getId()                      { return id; }
    public Deck getDeck()                    { return deck; }
    public String getCardApiId()             { return cardApiId; }
    public String getCardName()              { return cardName; }
    public void setCardName(String n)        { this.cardName = n; }
    public int getQuantity()                 { return quantity; }
    public void setQuantity(int q)           { this.quantity = q; }
}
