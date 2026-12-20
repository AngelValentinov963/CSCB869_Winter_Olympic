package nbu.uni.cscb869.winter_olympics.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BiathlonParticipantDTO {

    private Long athleteId;

    private String firstName;

    private String lastName;

    private String country;

    private BigDecimal skiingTimeSeconds;

    private Integer laps;

    private Integer totalShots;

    private Integer missedShots;

    private Integer penaltySeconds;

    private BigDecimal finalTimeSeconds;

    private Boolean finished;

    private boolean resultSubmitted;
}