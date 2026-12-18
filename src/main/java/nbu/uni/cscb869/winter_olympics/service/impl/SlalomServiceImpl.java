package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.Competition;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.SlalomCompetition;
import nbu.uni.cscb869.winter_olympics.data.entity.Result.SlalomResult;
import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.CompetitionRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ParticipationRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.SlalomResultRepository;
import nbu.uni.cscb869.winter_olympics.dto.SlalomParticipantDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomRunDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomResultDTO;
import nbu.uni.cscb869.winter_olympics.service.SlalomService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class SlalomServiceImpl implements SlalomService {

    private final CompetitionRepository competitionRepository;
    private final AthleteRepository athleteRepository;
    private final ParticipationRepository participationRepository;
    private final SlalomResultRepository slalomResultRepository;

    public SlalomServiceImpl(
            CompetitionRepository competitionRepository,
            AthleteRepository athleteRepository,
            ParticipationRepository participationRepository,
            SlalomResultRepository slalomResultRepository
    ) {
        this.competitionRepository = competitionRepository;
        this.athleteRepository = athleteRepository;
        this.participationRepository = participationRepository;
        this.slalomResultRepository = slalomResultRepository;
    }

    // ==========================================
    // GET REGISTERED PARTICIPANTS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<SlalomParticipantDTO> getParticipants(
            Long competitionId
    ) {

        getSlalomCompetition(competitionId);

        Map<Long, SlalomResult> results =
                slalomResultRepository
                        .findByCompetitionId(competitionId)
                        .stream()
                        .collect(Collectors.toMap(
                                result -> result.getAthlete().getId(),
                                Function.identity()
                        ));

        return participationRepository
                .findAllByCompetitionId(competitionId)
                .stream()
                .map(participation -> {

                    Athlete athlete = participation.getAthlete();

                    SlalomResult result = results.get(athlete.getId());

                    SlalomParticipantDTO dto =
                            new SlalomParticipantDTO();

                    dto.setAthleteId(athlete.getId());
                    dto.setFirstName(athlete.getFirstName());
                    dto.setLastName(athlete.getLastName());
                    dto.setCountry(athlete.getCountry());

                    if (result != null) {

                        dto.setFirstRunTime(
                                result.getFirstRunTime()
                        );

                        dto.setSecondRunTime(
                                result.getSecondRunTime()
                        );

                        dto.setFirstRunSubmitted(
                                result.isFirstRunSubmitted()
                        );

                        dto.setSecondRunSubmitted(
                                result.isSecondRunSubmitted()
                        );

                        dto.setTotalTime(
                                result.getFinalTime()
                        );

                        dto.setFinished(
                                Boolean.TRUE.equals(result.getFinished())
                        );
                    }

                    return dto;
                })
                .toList();
    }

    // ==========================================
    // FIRST RUN
    // ==========================================

    @Override
    public void submitFirstRun(SlalomRunDTO dto) {

        validateDTO(dto);

        SlalomCompetition competition =
                getSlalomCompetition(dto.getCompetitionId());

        Athlete athlete = getAthlete(dto.getAthleteId());

        validateRegistration(
                dto.getCompetitionId(),
                dto.getAthleteId()
        );

        // First-run results can be edited only before
        // the second run has started.

        boolean secondRunStarted = slalomResultRepository
                .findByCompetitionId(dto.getCompetitionId())
                .stream()
                .anyMatch(SlalomResult::isSecondRunSubmitted);

        if (secondRunStarted) {
            throw new IllegalStateException(
                    "First-run results cannot be edited after "
                            + "the second run has started."
            );
        }

        SlalomResult result = slalomResultRepository
                .findByCompetitionIdAndAthleteId(
                        dto.getCompetitionId(),
                        dto.getAthleteId()
                )
                .orElseGet(SlalomResult::new);

        result.setCompetition(competition);
        result.setAthlete(athlete);

        // Reset second-run and final-result data.

        result.setSecondRunTime(null);
        result.setSecondRunSubmitted(false);
        result.setFinalTime(null);
        result.setFinished(false);

        if (Boolean.TRUE.equals(dto.getDidNotFinish())) {

            result.setFirstRunTime(null);

        } else {

            validateTime(dto.getFirstRunTime());

            result.setFirstRunTime(dto.getFirstRunTime());
        }

        result.setFirstRunSubmitted(true);

        slalomResultRepository.save(result);
    }

    // ==========================================
    // SECOND RUN START ORDER
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<Long> getSecondRunStartOrder(Long competitionId) {

        SlalomCompetition competition =
                getSlalomCompetition(competitionId);

        validateFirstRunCompleted(competitionId);

        Integer finalistCount = competition.getFinalistCounts();

        if (finalistCount == null || finalistCount <= 0) {

            throw new IllegalStateException(
                    "Finalist count must be greater than zero."
            );
        }

        // Select the fastest athletes who finished the first run.

        List<SlalomParticipantDTO> finalists =
                getParticipants(competitionId)
                        .stream()
                        .filter(participant ->
                                participant.isFirstRunSubmitted()
                                        && participant.getFirstRunTime() != null
                        )
                        .sorted(
                                Comparator.comparing(
                                        SlalomParticipantDTO::getFirstRunTime
                                ).thenComparing(
                                        SlalomParticipantDTO::getAthleteId
                                )
                        )
                        .limit(finalistCount)
                        .toList();

        // The slowest finalist starts first.
        // The fastest finalist starts last.

        return finalists.stream()
                .sorted(
                        Comparator.comparing(
                                SlalomParticipantDTO::getFirstRunTime
                        ).thenComparing(
                                SlalomParticipantDTO::getAthleteId
                        ).reversed()
                )
                .map(SlalomParticipantDTO::getAthleteId)
                .toList();
    }

    // ==========================================
    // SECOND RUN
    // ==========================================

    @Override
    public void submitSecondRun(SlalomRunDTO dto) {

        validateDTO(dto);

        getSlalomCompetition(dto.getCompetitionId());

        validateRegistration(
                dto.getCompetitionId(),
                dto.getAthleteId()
        );

        SlalomResult result = slalomResultRepository
                .findByCompetitionIdAndAthleteId(
                        dto.getCompetitionId(),
                        dto.getAthleteId()
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "First-run result not found."
                        )
                );

        // Athlete must have finished the first run.

        if (!result.isFirstRunSubmitted()
                || result.getFirstRunTime() == null) {

            throw new IllegalStateException(
                    "Athlete did not finish the first run."
            );
        }

        // Check qualification for the second run.

        List<Long> startOrder =
                getSecondRunStartOrder(dto.getCompetitionId());

        if (!startOrder.contains(dto.getAthleteId())) {

            throw new IllegalArgumentException(
                    "Athlete did not qualify for the second run."
            );
        }

        // Existing second-run results can be edited.

        if (Boolean.TRUE.equals(dto.getDidNotFinish())) {

            result.setSecondRunTime(null);
            result.setFinalTime(null);
            result.setFinished(false);

        } else {

            // SlalomRunDTO uses firstRunTime for both submissions.

            validateTime(dto.getFirstRunTime());

            result.setSecondRunTime(dto.getFirstRunTime());

            BigDecimal finalTime = result.getFirstRunTime()
                    .add(result.getSecondRunTime());

            if (finalTime.compareTo(
                    new BigDecimal("9999999.999")) > 0) {

                throw new IllegalArgumentException(
                        "Total time exceeds the maximum allowed value."
                );
            }

            result.setFinalTime(finalTime);
            result.setFinished(true);
        }

        result.setSecondRunSubmitted(true);

        slalomResultRepository.save(result);
    }

    // ==========================================
    // FINAL RANKING
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<SlalomResultDTO> getFinalRanking(Long competitionId) {

        getSlalomCompetition(competitionId);

        List<SlalomParticipantDTO> participants =
                getParticipants(competitionId);

        // No final ranking before the first run is completed.

        if (participants.isEmpty()
                || participants.stream().anyMatch(
                participant -> !participant.isFirstRunSubmitted()
        )) {

            return List.of();
        }

        List<Long> finalists =
                getSecondRunStartOrder(competitionId);

        // No final ranking until all finalists have submitted
        // a second-run time or have been marked as DNF.

        boolean secondRunCompleted = participants.stream()
                .filter(participant ->
                        finalists.contains(participant.getAthleteId())
                )
                .allMatch(SlalomParticipantDTO::isSecondRunSubmitted);

        if (!secondRunCompleted) {
            return List.of();
        }

        List<SlalomResultDTO> ranking = participants.stream()
                .filter(participant ->
                        finalists.contains(participant.getAthleteId())
                                && participant.isFirstRunSubmitted()
                                && participant.isSecondRunSubmitted()
                                && participant.isFinished()
                                && participant.getFirstRunTime() != null
                                && participant.getSecondRunTime() != null
                                && participant.getTotalTime() != null
                )
                .map(participant -> {

                    SlalomResultDTO dto = new SlalomResultDTO();

                    dto.setAthleteId(
                            participant.getAthleteId()
                    );

                    dto.setAthleteFirstName(
                            participant.getFirstName()
                    );

                    dto.setAthleteLastName(
                            participant.getLastName()
                    );

                    dto.setCountry(
                            participant.getCountry()
                    );

                    dto.setFirstRunTime(
                            participant.getFirstRunTime()
                    );

                    dto.setSecondRunTime(
                            participant.getSecondRunTime()
                    );

                    dto.setTotalTime(
                            participant.getTotalTime()
                    );

                    return dto;
                })
                .sorted(
                        Comparator.comparing(
                                SlalomResultDTO::getTotalTime
                        ).thenComparing(
                                SlalomResultDTO::getAthleteId
                        )
                )
                .toList();

        // Assign ranking positions.

        for (int i = 0; i < ranking.size(); i++) {

            ranking.get(i).setRank(i + 1);
        }

        return ranking;
    }

    // ==========================================
    // VALIDATE FIRST RUN COMPLETION
    // ==========================================

    private void validateFirstRunCompleted(Long competitionId) {

        List<SlalomParticipantDTO> participants =
                getParticipants(competitionId);

        if (participants.isEmpty()) {

            throw new IllegalStateException(
                    "No athletes registered for this competition."
            );
        }

        boolean allSubmitted = participants.stream()
                .allMatch(SlalomParticipantDTO::isFirstRunSubmitted);

        if (!allSubmitted) {

            throw new IllegalStateException(
                    "All first-run results must be submitted."
            );
        }
    }

    // ==========================================
    // GET SLALOM COMPETITION
    // ==========================================

    private SlalomCompetition getSlalomCompetition(
            Long competitionId
    ) {

        Competition competition = competitionRepository
                .findById(competitionId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Competition not found: " + competitionId
                        )
                );

        if (!(competition instanceof SlalomCompetition slalomCompetition)) {

            throw new IllegalArgumentException(
                    "Competition is not a Slalom competition."
            );
        }

        return slalomCompetition;
    }

    // ==========================================
    // GET ATHLETE
    // ==========================================

    private Athlete getAthlete(Long athleteId) {

        return athleteRepository.findById(athleteId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Athlete not found: " + athleteId
                        )
                );
    }

    // ==========================================
    // VALIDATE REGISTRATION
    // ==========================================

    private void validateRegistration(
            Long competitionId,
            Long athleteId
    ) {

        boolean registered = participationRepository
                .existsByCompetitionIdAndAthleteId(
                        competitionId,
                        athleteId
                );

        if (!registered) {

            throw new IllegalArgumentException(
                    "Athlete is not registered for this competition."
            );
        }
    }

    // ==========================================
    // VALIDATE DTO
    // ==========================================

    private void validateDTO(SlalomRunDTO dto) {

        if (dto == null
                || dto.getCompetitionId() == null
                || dto.getAthleteId() == null) {

            throw new IllegalArgumentException(
                    "Competition ID and athlete ID are required."
            );
        }
    }

    // ==========================================
    // VALIDATE TIME
    // ==========================================

    private void validateTime(BigDecimal time) {

        if (time == null
                || time.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Run time must be greater than zero."
            );
        }

        if (time.stripTrailingZeros().scale() > 3) {

            throw new IllegalArgumentException(
                    "Run time must have at most three decimal places."
            );
        }

        if (time.compareTo(
                new BigDecimal("9999999.999")) > 0) {

            throw new IllegalArgumentException(
                    "Run time exceeds the maximum allowed value."
            );
        }
    }
}