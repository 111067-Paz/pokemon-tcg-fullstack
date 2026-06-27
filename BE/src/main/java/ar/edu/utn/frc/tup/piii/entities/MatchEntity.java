package ar.edu.utn.frc.tup.piii.entities;

import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.enums.VictoryType;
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
 *
 * <p>Players and decks are linked through JPA {@code @ManyToOne} relationships.
 * {@code player1}/{@code deck1} are mandatory (set on creation), while
 * {@code player2}/{@code deck2} remain {@code null} until a second player joins.</p>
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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_1_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_matches_player1"))
    private User player1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_2_id",
            foreignKey = @ForeignKey(name = "fk_matches_player2"))
    private User player2;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_1_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_matches_deck1"))
    private Deck deck1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deck_2_id",
            foreignKey = @ForeignKey(name = "fk_matches_deck2"))
    private Deck deck2;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private int version;

    @Column(nullable = false)
    private boolean player1Ready = false;

    @Column(nullable = false)
    private boolean player2Ready = false;

    // Result, mirrored here from GameState once the match reaches FINISHED
    // (see MatchPlayService) so ranking/history can be queried in SQL instead
    // of parsing the JSON game snapshot. Null winner = no winner (SUDDEN_DEATH).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id", foreignKey = @ForeignKey(name = "fk_matches_winner"))
    private User winner;

    @Enumerated(EnumType.STRING)
    @Column(name = "victory_type")
    private VictoryType victoryType;

    @Column
    private String name;
}
