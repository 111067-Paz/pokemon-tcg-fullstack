package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Abstract base class representing a Pokemon TCG card.
 * Uses SINGLE_TABLE inheritance strategy with dtype discriminator.
 */
@Entity
@Table(name = "cards")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "dtype", discriminatorType = DiscriminatorType.STRING)
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class Card {

    /**
     * Unique identifier for the card.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Unique identifier from Pokemon TCG API.
     */
    @Column(unique = true, nullable = false)
    private String apiId;

    /**
     * Name of the card.
     */
    @Column(nullable = false)
    private String name;

    /**
     * URL to small card image.
     */
    private String imageUrlSmall;

    /**
     * URL to large card image.
     */
    private String imageUrlLarge;

    /**
     * Set code this card belongs to.
     */
    @Column(nullable = false)
    private String setCode;

    /**
     * Name of the set this card belongs to.
     */
    private String setName;

    /**
     * Supertype of the card (Pokemon, Energy, Trainer).
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardSupertype supertype;

    /**
     * List of subtypes for this card.
     */
    @ElementCollection
    @CollectionTable(name = "card_subtypes", joinColumns = @JoinColumn(name = "card_id"))
    @Column(name = "subtype")
    private List<String> subtypes;

    /**
     * Ensure subtypes list is initialized.
     */
    public void initializeSubtypes() {
        if (this.subtypes == null) {
            this.subtypes = new ArrayList<>();
        }
    }
}
