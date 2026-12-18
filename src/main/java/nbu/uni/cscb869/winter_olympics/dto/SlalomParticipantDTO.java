package nbu.uni.cscb869.winter_olympics.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SlalomParticipantDTO {

    private Long athleteId;

    private String firstName;

    private String lastName;

    private String country;

    private BigDecimal firstRunTime;

    private BigDecimal secondRunTime;

    private boolean firstRunSubmitted;

    private boolean secondRunSubmitted;

    private BigDecimal totalTime;

    private boolean finished;
}