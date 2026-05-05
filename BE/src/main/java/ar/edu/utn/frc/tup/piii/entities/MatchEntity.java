package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a Pokemon TCG match.
 */
@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MatchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status;

    // Placeholder for User 1 ID - to be replaced with @ManyToOne when Member 2 is ready
    @Column(name = "player_1_id", nullable = false)
    private Long player1Id;

    // Placeholder for User 2 ID - to be replaced with @ManyToOne when Member 2 is ready
    @Column(name = "player_2_id")
    private Long player2Id;

    // Placeholder for Deck 1 ID - to be replaced with @ManyToOne when Member 2 is ready
    @Column(name = "deck_1_id", nullable = false)
    private Long deck1Id;

    // Placeholder for Deck 2 ID - to be replaced with @ManyToOne when Member 2 is ready
    @Column(name = "deck_2_id")
    private Long deck2Id;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private int version;
}
