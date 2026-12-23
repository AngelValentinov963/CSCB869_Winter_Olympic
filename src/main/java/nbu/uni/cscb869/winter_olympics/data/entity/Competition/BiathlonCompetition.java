package nbu.uni.cscb869.winter_olympics.data.entity.Competition;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class BiathlonCompetition extends Competition {

    // ==========================================
    // NUMBER OF LAPS
    // ==========================================

    @NotNull(message = "Number of laps is required.")
    @Min(
            value = 1,
            message = "A Biathlon competition must have at least one lap."
    )
    @Column(nullable = false)
    private Integer laps;

    // ==========================================
    // NUMBER OF SHOOTING STAGES
    // ==========================================

    @Min(
            value = 1,
            message = "At least one shooting stage is required."
    )
    @Column(name = "shooting_stages")
    private Integer shootingStages;

    // ==========================================
    // SHOTS PER SHOOTING STAGE
    // ==========================================

    @Min(
            value = 1,
            message = "Each shooting stage must have at least one shot."
    )
    @Column(name = "shots_per_stage")
    private Integer shotsPerStage;

    // ==========================================
    // VALIDATE SHOOTING STAGES
    // ==========================================

    @JsonIgnore
    @AssertTrue(
            message = "Shooting stages cannot exceed the number of laps."
    )
    public boolean isShootingStageCountValid() {

        if (laps == null || shootingStages == null) {
            return true;
        }

        return shootingStages <= laps;
    }

    // ==========================================
    // VALIDATE SHOOTING CONFIGURATION
    // ==========================================

    private void validateShootingConfiguration() {

        if (laps == null || laps < 1) {

            throw new IllegalStateException(
                    "The number of laps is missing or invalid."
            );
        }

        if (shootingStages == null || shootingStages < 1) {

            throw new IllegalStateException(
                    "The number of shooting stages is missing or invalid."
            );
        }

        if (shotsPerStage == null || shotsPerStage < 1) {

            throw new IllegalStateException(
                    "The number of shots per stage is missing or invalid."
            );
        }

        if (shootingStages > laps) {

            throw new IllegalStateException(
                    "Shooting stages cannot exceed the number of laps."
            );
        }

        long totalShots = (long) shootingStages * shotsPerStage;

        if (totalShots > Integer.MAX_VALUE / 60L) {

            throw new IllegalStateException(
                    "The shooting configuration exceeds the supported penalty range."
            );
        }
    }

    // ==========================================
    // CALCULATE TOTAL POSSIBLE SHOTS
    // ==========================================

    public int calculateTotalShots() {

        validateShootingConfiguration();

        return Math.multiplyExact(
                shootingStages,
                shotsPerStage
        );
    }

    // ==========================================
    // CALCULATE COMPLETED SHOOTING STAGES
    // ==========================================

    public int calculateCompletedShootingStages(
            int completedLaps
    ) {

        validateShootingConfiguration();

        if (completedLaps < 0 || completedLaps > laps) {

            throw new IllegalArgumentException(
                    "Completed laps must be between 0 and "
                            + laps
                            + "."
            );
        }

        return Math.min(
                completedLaps,
                shootingStages
        );
    }

    // ==========================================
    // CALCULATE POSSIBLE SHOTS FOR COMPLETED LAPS
    // ==========================================

    public int calculatePossibleShots(
            int completedLaps
    ) {

        int completedShootingStages =
                calculateCompletedShootingStages(
                        completedLaps
                );

        return Math.multiplyExact(
                completedShootingStages,
                shotsPerStage
        );
    }
}