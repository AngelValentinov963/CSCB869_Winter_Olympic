package nbu.uni.cscb869.winter_olympics.service;

import nbu.uni.cscb869.winter_olympics.dto.BiathlonInputDTO;
import nbu.uni.cscb869.winter_olympics.dto.BiathlonParticipantDTO;
import nbu.uni.cscb869.winter_olympics.dto.BiathlonResultDTO;

import java.util.List;

public interface BiathlonService {

    // GET REGISTERED PARTICIPANTS
    List<BiathlonParticipantDTO> getParticipants(
            Long competitionId
    );

    // ENTER SKIING TIME
    void enterSkiTime(
            Long competitionId,
            Long athleteId,
            Double skiTime
    );

    // ENTER MISSED SHOTS
    void enterMisses(
            Long competitionId,
            Long athleteId,
            Integer misses
    );

    // CALCULATE FINAL RESULT FOR A SINGLE ATHLETE
    BiathlonResultDTO calculateAthleteFinalResult(
            Long competitionId,
            BiathlonInputDTO dto
    );

    // CALCULATE COMPETITION RANKING
    List<BiathlonResultDTO> calculateRanking(
            Long competitionId
    );
}