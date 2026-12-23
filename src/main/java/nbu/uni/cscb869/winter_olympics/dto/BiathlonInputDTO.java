package nbu.uni.cscb869.winter_olympics.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BiathlonInputDTO {

    // ==========================================
    // ATHLETE
    // ==========================================

    @NotNull(message = "Athlete ID is required.")
    @Positive(message = "Athlete ID must be positive.")
    private Long athleteId;

    private String athleteName;

    // ==========================================
    // SKIING TIME
    // ==========================================

    @DecimalMin(
            value = "0.001",
            message = "Skiing time must be positive."
    )
    @Digits(
            integer = 7,
            fraction = 3,
            message = "Skiing time must have at most seven integer digits and three decimal places."
    )
    private BigDecimal skiingTimeSeconds;

    // ==========================================
    // MISSED SHOTS
    // ==========================================

    @NotNull(message = "Missed shots are required.")
    @Min(
            value = 0,
            message = "Missed shots cannot be negative."
    )
    private Integer missedShots;

    // ==========================================
    // COMPLETED LAPS
    // ==========================================

    @NotNull(message = "Completed laps are required.")
    @Min(
            value = 0,
            message = "Completed laps cannot be negative."
    )
    private Integer laps;

    // ==========================================
    // FINISH STATUS
    // ==========================================

    @NotNull(message = "Finish status is required.")
    private Boolean finished;

    // ==========================================
    // CONDITIONAL SKIING TIME VALIDATION
    // ==========================================

    @JsonIgnore
    @AssertTrue(
            message = "Skiing time is required for athletes who finish the competition."
    )
    public boolean isSkiingTimeValid() {

        if (!Boolean.TRUE.equals(finished)) {
            return true;
        }

        return skiingTimeSeconds != null
                && skiingTimeSeconds.compareTo(BigDecimal.ZERO) > 0;
    }

    // ==========================================
    // CONDITIONAL LAP VALIDATION
    // ==========================================

    @JsonIgnore
    @AssertTrue(
            message = "A finished athlete must complete at least one lap."
    )
    public boolean isCompletedLapCountValid() {

        if (!Boolean.TRUE.equals(finished)) {
            return true;
        }

        return laps != null && laps > 0;
    }
}