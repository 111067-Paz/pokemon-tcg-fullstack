package ar.edu.utn.frc.tup.piii.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a snapshot of the game state.
 * Append-only, but uses @Version for optimistic locking on concurrent access to the snapshot entity itself.
 */
@Entity
@Table(name = "game_snapshots")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GameSnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String snapshotData;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;

    @Version
    private int version;
}
