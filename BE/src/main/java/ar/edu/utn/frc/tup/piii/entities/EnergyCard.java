package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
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
 * Entity class representing an Energy card.
 */
@Entity
@DiscriminatorValue("ENERGY")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class EnergyCard extends Card {

    /**
     * Type of energy for this card.
     */
    @Enumerated(EnumType.STRING)
    private EnergyType energyType;

    /**
     * Whether this is a basic energy card.
     */
    @Column(name = "is_basic")
    private Boolean isBasic;
}
