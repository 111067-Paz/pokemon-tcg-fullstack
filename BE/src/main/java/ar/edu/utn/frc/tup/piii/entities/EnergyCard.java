package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Energy card entity.
 */
@Entity
@DiscriminatorValue("ENERGY")
@Getter
@Setter
@NoArgsConstructor
public class EnergyCard extends Card {

    @Enumerated(EnumType.STRING)
    private EnergyType energyType;

    private boolean basic;
}
