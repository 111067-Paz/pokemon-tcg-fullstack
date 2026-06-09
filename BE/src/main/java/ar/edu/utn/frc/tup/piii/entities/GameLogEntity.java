package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing an immutable log entry for a game action.
 */
@Entity
@Table(name = "game_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GameLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private Long matchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false)
    private GameActionType actionType;

    @Column(name = "player_id")
    private Long playerId;

    @Column(name = "turn_number")
    private Integer turnNumber;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Column(length = 1000)
    private String description;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime timestamp;
}
