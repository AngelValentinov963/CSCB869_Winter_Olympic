package nbu.uni.cscb869.winter_olympics.data.entity.Result;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "biathlon_result")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BiathlonResult extends Result {

    // ==========================================
    // SKIING TIME
    // ==========================================

    @NotNull
    @DecimalMin("0.001")
    @Digits(integer = 7, fraction = 3)
    @Column(
            name = "ski_time",
            precision = 10,
            scale = 3
    )
    private BigDecimal skiTime;

    // ==========================================
    // COMPLETED LAPS
    // ==========================================

    @Min(0)
    @Column(nullable = true)
    private Integer laps;

    // ==========================================
    // TOTAL SHOTS
    // ==========================================

    @NotNull
    @Min(0)
    @Column(name = "total_shots", nullable = false)
    private Integer totalShots;

    // ==========================================
    // MISSED SHOTS
    // ==========================================

    @NotNull
    @Min(0)
    @Column(name = "misses", nullable = false)
    private Integer misses;

    // ==========================================
    // PENALTY SECONDS
    // ==========================================

    @NotNull
    @Min(0)
    @Column(name = "penalty_seconds", nullable = false)
    private Integer penaltySeconds;
}