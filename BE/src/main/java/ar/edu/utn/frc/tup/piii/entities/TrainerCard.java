package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Entity class representing a Trainer card.
 */
@Entity
@DiscriminatorValue("TRAINER")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class TrainerCard extends Card {

    /**
     * Subtype of the Trainer card.
     */
    @Enumerated(EnumType.STRING)
    private TrainerSubtype trainerSubtype;

    /**
     * Effect text describing what this card does.
     */
    @Column(columnDefinition = "TEXT")
    private String effectText;
}
