package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Trainer card entity.
 */
@Entity
@DiscriminatorValue("TRAINER")
@Getter
@Setter
@NoArgsConstructor
public class TrainerCard extends Card {

    @Enumerated(EnumType.STRING)
    private TrainerSubtype trainerSubtype;

    private String effectText;
}
