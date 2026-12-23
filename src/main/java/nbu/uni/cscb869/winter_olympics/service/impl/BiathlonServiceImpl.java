package nbu.uni.cscb869.winter_olympics.service.impl;

import lombok.RequiredArgsConstructor;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.BiathlonCompetition;
import nbu.uni.cscb869.winter_olympics.data.entity.Result.BiathlonResult;

import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.BiathlonResultRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.CompetitionRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ParticipationRepository;

import nbu.uni.cscb869.winter_olympics.dto.BiathlonInputDTO;
import nbu.uni.cscb869.winter_olympics.dto.BiathlonParticipantDTO;
import nbu.uni.cscb869.winter_olympics.dto.BiathlonResultDTO;

import nbu.uni.cscb869.winter_olympics.service.BiathlonService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BiathlonServiceImpl implements BiathlonService {

    private static final int PENALTY_PER_MISS = 60;
    private static final int TIME_PRECISION = 3;

    private final BiathlonResultRepository biathlonResultRepository;
    private final CompetitionRepository competitionRepository;
    private final AthleteRepository athleteRepository;
    private final ParticipationRepository participationRepository;

    // ==========================================
    // GET COMPETITION PARTICIPANTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<BiathlonParticipantDTO> getParticipants(
            Long competitionId
    ) {

        BiathlonCompetition competition =
                getBiathlonCompetition(competitionId);

        List<BiathlonResult> results =
                biathlonResultRepository.findByCompetitionId(
                        competitionId
                );

        Map<Long, BiathlonResult> resultsByAthleteId =
                results.stream()
                        .collect(Collectors.toMap(
                                result -> result.getAthlete().getId(),
                                Function.identity()
                        ));

        return competition.getParticipations()
                .stream()
                .map(participation -> {

                    Athlete athlete = participation.getAthlete();

                    BiathlonResult result =
                            resultsByAthleteId.get(athlete.getId());

                    BiathlonParticipantDTO dto =
                            new BiathlonParticipantDTO();

                    dto.setAthleteId(athlete.getId());
                    dto.setFirstName(athlete.getFirstName());
                    dto.setLastName(athlete.getLastName());
                    dto.setCountry(athlete.getCountry());

                    if (result != null) {

                        dto.setSkiingTimeSeconds(
                                result.getSkiTime()
                        );

                        dto.setLaps(
                                result.getLaps()
                        );

                        dto.setTotalShots(
                                result.getTotalShots()
                        );

                        dto.setMissedShots(
                                result.getMisses()
                        );

                        dto.setPenaltySeconds(
                                result.getPenaltySeconds()
                        );

                        dto.setFinalTimeSeconds(
                                result.getFinalTime()
                        );

                        dto.setFinished(
                                result.getFinished()
                        );

                        dto.setResultSubmitted(
                                isResultSubmitted(result)
                        );

                    } else {

                        dto.setResultSubmitted(false);
                    }

                    return dto;
                })
                .sorted(
                        Comparator.comparing(
                                BiathlonParticipantDTO::getAthleteId
                        )
                )
                .toList();
    }

    // ==========================================
    // ENTER OR UPDATE SKIING TIME
    // ==========================================

    @Override
    public void enterSkiTime(
            Long competitionId,
            Long athleteId,
            Double skiTime
    ) {

        if (skiTime == null
                || !Double.isFinite(skiTime)
                || skiTime <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skiing time must be greater than zero."
            );
        }

        BigDecimal validatedTime = validateSkiTime(
                BigDecimal.valueOf(skiTime)
        );

        BiathlonCompetition competition =
                getBiathlonCompetition(competitionId);

        validateCompetitionConfiguration(competition);

        BiathlonResult result = getOrCreateResult(
                competition,
                athleteId
        );

        result.setSkiTime(validatedTime);

        updateFinalTime(result, competition);

        biathlonResultRepository.save(result);
    }

    // ==========================================
    // ENTER OR UPDATE MISSED SHOTS
    // ==========================================

    @Override
    public void enterMisses(
            Long competitionId,
            Long athleteId,
            Integer misses
    ) {

        BiathlonCompetition competition =
                getBiathlonCompetition(competitionId);

        validateCompetitionConfiguration(competition);

        BiathlonResult result = getOrCreateResult(
                competition,
                athleteId
        );

        // For a partial result without recorded laps,
        // validate against the maximum competition capacity.

        int completedLaps = result.getLaps() == null
                ? competition.getLaps()
                : result.getLaps();

        validateLaps(
                competition,
                completedLaps,
                Boolean.TRUE.equals(result.getFinished())
        );

        int possibleShots = competition.calculatePossibleShots(
                completedLaps
        );

        validateMissedShots(misses, possibleShots);

        result.setMisses(misses);
        result.setTotalShots(possibleShots);

        updateFinalTime(result, competition);

        biathlonResultRepository.save(result);
    }

    // ==========================================
    // CALCULATE FINAL ATHLETE RESULT
    // ==========================================

    @Override
    public BiathlonResultDTO calculateAthleteFinalResult(
            Long competitionId,
            BiathlonInputDTO dto
    ) {

        if (dto == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Biathlon input cannot be null."
            );
        }

        if (dto.getAthleteId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Athlete ID is required."
            );
        }

        if (dto.getFinished() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Finished status is required."
            );
        }

        // Retrieve competition

        BiathlonCompetition competition =
                getBiathlonCompetition(competitionId);

        validateCompetitionConfiguration(competition);

        // Validate completed laps

        validateLaps(
                competition,
                dto.getLaps(),
                dto.getFinished()
        );

        // Validate skiing time

        BigDecimal skiingTime = null;

        if (Boolean.TRUE.equals(dto.getFinished())
                || dto.getSkiingTimeSeconds() != null) {

            skiingTime = validateSkiTime(
                    dto.getSkiingTimeSeconds()
            );
        }

        // Calculate available shots automatically

        int possibleShots = competition.calculatePossibleShots(
                dto.getLaps()
        );

        // Validate missed shots

        validateMissedShots(
                dto.getMissedShots(),
                possibleShots
        );

        // Retrieve an existing result or create a new one

        BiathlonResult result = getOrCreateResult(
                competition,
                dto.getAthleteId()
        );

        // Update result information

        result.setSkiTime(skiingTime);

        result.setLaps(
                dto.getLaps()
        );

        result.setTotalShots(
                possibleShots
        );

        result.setMisses(
                dto.getMissedShots()
        );

        result.setFinished(
                dto.getFinished()
        );

        // Calculate penalties and final time

        updateFinalTime(result, competition);

        // Synchronize participation DNF status

        updateParticipationStatus(
                competitionId,
                dto.getAthleteId(),
                dto.getFinished()
        );

        // Save result

        BiathlonResult savedResult =
                biathlonResultRepository.save(result);

        return toDto(savedResult);
    }

    // ==========================================
    // CALCULATE FINAL COMPETITION RANKING
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<BiathlonResultDTO> calculateRanking(
            Long competitionId
    ) {

        BiathlonCompetition competition =
                getBiathlonCompetition(competitionId);

        List<BiathlonResult> results =
                biathlonResultRepository.findByCompetitionId(
                        competitionId
                );

        // Only athletes who have completed the competition
        // and have a valid final time participate in ranking.

        List<BiathlonResult> rankedResults =
                results.stream()

                        .filter(result ->
                                Boolean.TRUE.equals(
                                        result.getFinished()
                                )
                        )

                        .filter(result ->
                                result.getSkiTime() != null
                        )

                        .filter(result ->
                                result.getSkiTime()
                                        .compareTo(BigDecimal.ZERO) > 0
                        )

                        .filter(result ->
                                result.getFinalTime() != null
                        )

                        .filter(result ->
                                result.getMisses() != null
                                        && result.getMisses() >= 0
                        )

                        .filter(result ->
                                result.getLaps() != null
                                        && Objects.equals(
                                        result.getLaps(),
                                        competition.getLaps()
                                )
                        )

                        .sorted(
                                Comparator
                                        .comparing(
                                                BiathlonResult::getFinalTime
                                        )
                                        .thenComparing(
                                                result ->
                                                        result.getAthlete()
                                                                .getId()
                                        )
                        )

                        .toList();

        List<BiathlonResultDTO> ranking = new ArrayList<>();

        BigDecimal previousTime = null;

        int currentRank = 0;

        for (int i = 0; i < rankedResults.size(); i++) {

            BiathlonResult result = rankedResults.get(i);

            // Equal final times receive the same rank.

            if (previousTime == null
                    || result.getFinalTime()
                    .compareTo(previousTime) != 0) {

                currentRank = i + 1;
            }

            BiathlonResultDTO dto = toDto(result);

            dto.setRank(currentRank);

            ranking.add(dto);

            previousTime = result.getFinalTime();
        }

        return ranking;
    }

    // ==========================================
    // GET OR CREATE BIATHLON RESULT
    // ==========================================

    private BiathlonResult getOrCreateResult(
            BiathlonCompetition competition,
            Long athleteId
    ) {

        if (athleteId == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Athlete ID is required."
            );
        }

        Athlete athlete = athleteRepository
                .findById(athleteId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Athlete not found with ID: "
                                        + athleteId
                        )
                );

        // Check whether athlete is registered

        boolean registered = participationRepository
                .existsByCompetitionIdAndAthleteId(
                        competition.getId(),
                        athleteId
                );

        if (!registered) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Athlete is not registered for this competition."
            );
        }

        // Return existing result to support editing

        return biathlonResultRepository
                .findByCompetitionIdAndAthleteId(
                        competition.getId(),
                        athleteId
                )
                .orElseGet(() -> {

                    BiathlonResult newResult =
                            new BiathlonResult();

                    newResult.setCompetition(competition);
                    newResult.setAthlete(athlete);
                    newResult.setMisses(0);
                    newResult.setTotalShots(0);
                    newResult.setPenaltySeconds(0);
                    newResult.setFinished(false);

                    return newResult;
                });
    }

    // ==========================================
    // GET BIATHLON COMPETITION
    // ==========================================

    private BiathlonCompetition getBiathlonCompetition(
            Long competitionId
    ) {

        if (competitionId == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition ID is required."
            );
        }

        return competitionRepository.findById(competitionId)

                .filter(BiathlonCompetition.class::isInstance)

                .map(BiathlonCompetition.class::cast)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Biathlon competition not found with ID: "
                                        + competitionId
                        )
                );
    }

    // ==========================================
    // VALIDATE COMPETITION CONFIGURATION
    // ==========================================

    private void validateCompetitionConfiguration(
            BiathlonCompetition competition
    ) {

        if (competition.getLaps() == null
                || competition.getLaps() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The competition has an invalid number of laps."
            );
        }

        if (competition.getShootingStages() == null
                || competition.getShootingStages() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Configure the shooting stages before entering results."
            );
        }

        if (competition.getShotsPerStage() == null
                || competition.getShotsPerStage() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Configure the shots per stage before entering results."
            );
        }

        if (competition.getShootingStages()
                > competition.getLaps()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Shooting stages cannot exceed the number of laps."
            );
        }

        long totalShots =
                (long) competition.getShootingStages()
                        * competition.getShotsPerStage();

        if (totalShots > Integer.MAX_VALUE / PENALTY_PER_MISS) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The shooting configuration exceeds the supported penalty range."
            );
        }
    }

    // ==========================================
    // VALIDATE SKIING TIME
    // ==========================================

    private BigDecimal validateSkiTime(
            BigDecimal skiingTime
    ) {

        if (skiingTime == null
                || skiingTime.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skiing time must be greater than zero."
            );
        }

        try {

            return skiingTime.setScale(
                    TIME_PRECISION,
                    RoundingMode.UNNECESSARY
            );

        } catch (ArithmeticException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skiing time must have at most three decimal places."
            );
        }
    }

    // ==========================================
    // VALIDATE COMPLETED LAPS
    // ==========================================

    private void validateLaps(
            BiathlonCompetition competition,
            Integer completedLaps,
            boolean finished
    ) {

        if (completedLaps == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completed laps are required."
            );
        }

        if (completedLaps < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completed laps cannot be negative."
            );
        }

        if (completedLaps > competition.getLaps()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Completed laps cannot exceed "
                            + competition.getLaps()
                            + "."
            );
        }

        if (finished
                && !Objects.equals(
                completedLaps,
                competition.getLaps()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A finished athlete must complete all "
                            + competition.getLaps()
                            + " laps."
            );
        }
    }

    // ==========================================
    // VALIDATE MISSED SHOTS
    // ==========================================

    private void validateMissedShots(
            Integer missedShots,
            int possibleShots
    ) {

        if (missedShots == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Missed shots are required."
            );
        }

        if (missedShots < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Missed shots cannot be negative."
            );
        }

        if (missedShots > possibleShots) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Missed shots cannot exceed "
                            + possibleShots
                            + " available shots."
            );
        }
    }

    // ==========================================
    // CALCULATE PENALTIES AND FINAL TIME
    // ==========================================

    private void updateFinalTime(
            BiathlonResult result,
            BiathlonCompetition competition
    ) {

        int misses = result.getMisses() == null
                ? 0
                : result.getMisses();

        // Recalculate available shots when laps are known

        if (result.getLaps() != null) {

            validateLaps(
                    competition,
                    result.getLaps(),
                    Boolean.TRUE.equals(result.getFinished())
            );

            int possibleShots =
                    competition.calculatePossibleShots(
                            result.getLaps()
                    );

            validateMissedShots(misses, possibleShots);

            result.setTotalShots(possibleShots);

        } else {

            validateMissedShots(
                    misses,
                    competition.calculatePossibleShots(
                            competition.getLaps()
                    )
            );
        }

        // Calculate penalty seconds

        int penaltySeconds = misses * PENALTY_PER_MISS;

        result.setPenaltySeconds(penaltySeconds);

        // DNF and incomplete results have no final time

        if (result.getSkiTime() == null
                || result.getLaps() == null
                || !Boolean.TRUE.equals(result.getFinished())) {

            result.setFinalTime(null);

            return;
        }

        // Calculate final time

        BigDecimal penalty = BigDecimal.valueOf(
                penaltySeconds
        );

        BigDecimal finalTime = result.getSkiTime()
                .add(penalty)
                .setScale(
                        TIME_PRECISION,
                        RoundingMode.UNNECESSARY
                );

        result.setFinalTime(finalTime);
    }

    // ==========================================
    // UPDATE PARTICIPATION STATUS
    // ==========================================

    private void updateParticipationStatus(
            Long competitionId,
            Long athleteId,
            boolean finished
    ) {

        Participation participation = participationRepository
                .findByCompetitionIdAndAthleteId(
                        competitionId,
                        athleteId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Competition participation was not found."
                        )
                );

        participation.setDidNotFinish(!finished);

        participationRepository.save(participation);
    }

    // ==========================================
    // CHECK WHETHER RESULT IS SUBMITTED
    // ==========================================

    private boolean isResultSubmitted(
            BiathlonResult result
    ) {

        if (result == null
                || result.getLaps() == null
                || result.getMisses() == null
                || result.getFinished() == null) {

            return false;
        }

        // A DNF result can be submitted without a skiing time.

        if (Boolean.FALSE.equals(result.getFinished())) {
            return true;
        }

        return result.getSkiTime() != null
                && result.getFinalTime() != null;
    }

    // ==========================================
    // CONVERT RESULT ENTITY TO DTO
    // ==========================================

    private BiathlonResultDTO toDto(
            BiathlonResult result
    ) {

        BiathlonResultDTO dto = new BiathlonResultDTO();

        dto.setAthleteId(
                result.getAthlete().getId()
        );

        dto.setAthleteFirstName(
                result.getAthlete().getFirstName()
        );

        dto.setAthleteLastName(
                result.getAthlete().getLastName()
        );

        dto.setCountry(
                result.getAthlete().getCountry()
        );

        dto.setSkiingTimeSeconds(
                result.getSkiTime()
        );

        dto.setLaps(
                result.getLaps()
        );

        dto.setTotalShots(
                result.getTotalShots()
        );

        dto.setMissedShots(
                result.getMisses()
        );

        dto.setPenaltySeconds(
                result.getPenaltySeconds()
        );

        dto.setFinalTimeSeconds(
                result.getFinalTime()
        );

        dto.setFinished(
                result.getFinished()
        );

        return dto;
    }
}