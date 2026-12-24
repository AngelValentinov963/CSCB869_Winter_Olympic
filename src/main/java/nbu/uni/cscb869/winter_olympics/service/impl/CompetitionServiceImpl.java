package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Olympic;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;

import nbu.uni.cscb869.winter_olympics.data.entity.Competition.Competition;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.SlalomCompetition;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.BiathlonCompetition;

import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.CompetitionRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ParticipationRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.OlympicRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.BiathlonResultRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ResultRepository;

import nbu.uni.cscb869.winter_olympics.service.CompetitionService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Period;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class CompetitionServiceImpl implements CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final AthleteRepository athleteRepository;
    private final ParticipationRepository participationRepository;
    private final OlympicRepository olympicRepository;
    private final BiathlonResultRepository biathlonResultRepository;
    private final ResultRepository resultRepository;

    public CompetitionServiceImpl(
            CompetitionRepository competitionRepository,
            AthleteRepository athleteRepository,
            ParticipationRepository participationRepository,
            OlympicRepository olympicRepository,
            BiathlonResultRepository biathlonResultRepository,
            ResultRepository resultRepository
    ) {

        this.competitionRepository = competitionRepository;
        this.athleteRepository = athleteRepository;
        this.participationRepository = participationRepository;
        this.olympicRepository = olympicRepository;
        this.biathlonResultRepository = biathlonResultRepository;
        this.resultRepository = resultRepository;
    }

    // ==========================================
    // CREATE COMPETITION
    // ==========================================

    @Override
    public Competition create(Competition competition) {

        validateCompetition(competition);

        Olympic olympic = resolveOlympic(competition);

        competition.setId(null);

        competition.setName(
                competition.getName().trim()
        );

        competition.setOlympic(olympic);

        competition.setParticipations(
                new ArrayList<>()
        );

        return competitionRepository.save(competition);
    }

    // ==========================================
    // UPDATE COMPETITION
    // ==========================================

    @Override
    public Competition update(
            Long id,
            Competition updatedCompetition
    ) {

        validateCompetition(updatedCompetition);

        Competition existingCompetition = getById(id);

        Olympic olympic = resolveOlympic(updatedCompetition);

        boolean started = hasCompetitionStarted(id);

        // Validate common competition restrictions

        if (started) {

            validateStartedCompetitionChanges(
                    existingCompetition,
                    updatedCompetition,
                    olympic
            );
        }

        // Update Slalom competition

        if (
                existingCompetition instanceof SlalomCompetition existingSlalom
                        && updatedCompetition instanceof SlalomCompetition updatedSlalom
        ) {

            updateSlalomConfiguration(
                    existingSlalom,
                    updatedSlalom,
                    started
            );
        }

        // Update Biathlon competition

        else if (
                existingCompetition instanceof BiathlonCompetition existingBiathlon
                        && updatedCompetition instanceof BiathlonCompetition updatedBiathlon
        ) {

            updateBiathlonConfiguration(
                    existingBiathlon,
                    updatedBiathlon,
                    started
            );
        }

        // Prevent changing competition discipline

        else {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition type cannot be changed."
            );
        }

        // Validate existing athlete registrations

        if (!started) {

            validateExistingParticipants(
                    id,
                    updatedCompetition,
                    olympic
            );
        }

        // Update common competition fields

        existingCompetition.setName(
                updatedCompetition.getName().trim()
        );

        existingCompetition.setMinAge(
                updatedCompetition.getMinAge()
        );

        existingCompetition.setAllowedGender(
                updatedCompetition.getAllowedGender()
        );

        existingCompetition.setOlympic(olympic);

        return competitionRepository.save(
                existingCompetition
        );
    }

    // ==========================================
    // GET COMPETITION BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Competition getById(Long id) {

        if (id == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition ID is required."
            );
        }

        return competitionRepository.findById(id)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Competition with ID "
                                        + id
                                        + " does not exist."
                        )
                );
    }

    // ==========================================
    // GET ALL COMPETITIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<Competition> getAll() {

        return competitionRepository.findAll();
    }

    // ==========================================
    // REGISTER ATHLETE
    // ==========================================

    @Override
    public boolean registerAthlete(
            Long competitionId,
            Long athleteId
    ) {

        Competition competition = getById(competitionId);

        // Prevent registration after competition starts

        validateRegistrationOpen(competitionId);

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
                                "Athlete with ID "
                                        + athleteId
                                        + " does not exist."
                        )
                );

        // Validate athlete eligibility

        if (!isAthleteEligible(
                competition,
                athlete,
                competition.getOlympic()
        )) {

            return false;
        }

        // Prevent duplicate registrations

        boolean alreadyRegistered =
                participationRepository
                        .existsByCompetitionIdAndAthleteId(
                                competitionId,
                                athleteId
                        );

        if (alreadyRegistered) {
            return false;
        }

        // Create participation

        Participation participation = new Participation();

        participation.setAthlete(athlete);

        participation.setCompetition(competition);

        participation.setDidNotFinish(false);

        participationRepository.save(participation);

        return true;
    }

    // ==========================================
    // UNREGISTER ATHLETE
    // ==========================================

    @Override
    public boolean unregisterAthlete(
            Long competitionId,
            Long athleteId
    ) {

        getById(competitionId);

        if (athleteId == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Athlete ID is required."
            );
        }

        // Prevent cancellation after competition starts

        if (hasCompetitionStarted(competitionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration cannot be cancelled after "
                            + "the competition has started."
            );
        }

        Participation participation = participationRepository
                .findByCompetitionIdAndAthleteId(
                        competitionId,
                        athleteId
                )
                .orElse(null);

        if (participation == null) {
            return false;
        }

        participationRepository.delete(participation);

        return true;
    }

    // ==========================================
    // VALIDATE ATHLETE ELIGIBILITY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public boolean validateAthlete(
            Long competitionId,
            Athlete athlete
    ) {

        Competition competition = getById(competitionId);

        return isAthleteEligible(
                competition,
                athlete,
                competition.getOlympic()
        );
    }

    // ==========================================
    // CHECK AGE AND GENDER
    // ==========================================

    private boolean isAthleteEligible(
            Competition competition,
            Athlete athlete,
            Olympic olympic
    ) {

        if (athlete == null
                || athlete.getBirthDate() == null
                || athlete.getGender() == null) {

            return false;
        }

        // Validate gender

        if (athlete.getGender()
                != competition.getAllowedGender()) {

            return false;
        }

        // Determine reference date

        LocalDate referenceDate = LocalDate.now();

        if (olympic != null
                && olympic.getYear() != null) {

            referenceDate = olympic
                    .getYear()
                    .toLocalDate();
        }

        // Prevent invalid birth dates

        if (athlete.getBirthDate().isAfter(referenceDate)) {

            return false;
        }

        // Calculate age at the Olympic Games

        int age = Period.between(
                athlete.getBirthDate(),
                referenceDate
        ).getYears();

        return age >= competition.getMinAge();
    }

    // ==========================================
    // DELETE COMPETITION
    // ==========================================

    @Override
    public void delete(Long id) {

        Competition competition = getById(id);

        // Protect existing competition results

        if (hasCompetitionStarted(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete a competition with recorded results."
            );
        }

        competitionRepository.delete(competition);
    }

    // ==========================================
    // CHECK IF COMPETITION HAS STARTED
    // ==========================================

    private boolean hasCompetitionStarted(
            Long competitionId
    ) {

        return resultRepository.existsByCompetitionId(
                competitionId
        );
    }

    // ==========================================
    // VALIDATE REGISTRATION AVAILABILITY
    // ==========================================

    private void validateRegistrationOpen(
            Long competitionId
    ) {

        if (hasCompetitionStarted(competitionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Registration is closed because "
                            + "the competition has already started."
            );
        }
    }

    // ==========================================
    // VALIDATE CHANGES TO STARTED COMPETITIONS
    // ==========================================

    private void validateStartedCompetitionChanges(
            Competition existing,
            Competition updated,
            Olympic olympic
    ) {

        // Prevent changing minimum age

        if (existing.getMinAge() != updated.getMinAge()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Minimum age cannot be changed after "
                            + "the competition has started."
            );
        }

        // Prevent changing gender

        if (existing.getAllowedGender()
                != updated.getAllowedGender()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Allowed gender cannot be changed after "
                            + "the competition has started."
            );
        }

        // Prevent moving competition to another Olympics

        if (existing.getOlympic() == null
                || !Objects.equals(
                existing.getOlympic().getId(),
                olympic.getId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Olympic Games cannot be changed after "
                            + "the competition has started."
            );
        }
    }

    // ==========================================
    // VALIDATE EXISTING PARTICIPANTS
    // ==========================================

    private void validateExistingParticipants(
            Long competitionId,
            Competition updatedCompetition,
            Olympic olympic
    ) {

        List<Participation> participations =
                participationRepository
                        .findAllByCompetitionId(competitionId);

        for (Participation participation : participations) {

            Athlete athlete = participation.getAthlete();

            if (!isAthleteEligible(
                    updatedCompetition,
                    athlete,
                    olympic
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The updated competition requirements "
                                + "would make an existing participant "
                                + "ineligible. Review registrations first."
                );
            }
        }
    }

    // ==========================================
    // RESOLVE OLYMPIC ENTITY
    // ==========================================

    private Olympic resolveOlympic(
            Competition competition
    ) {

        if (competition.getOlympic() == null
                || competition.getOlympic().getId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Olympic Games are required."
            );
        }

        Long olympicId = competition.getOlympic().getId();

        return olympicRepository.findById(olympicId)

                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Olympic Games with ID "
                                        + olympicId
                                        + " do not exist."
                        )
                );
    }

    // ==========================================
    // VALIDATE COMPETITION
    // ==========================================

    private void validateCompetition(
            Competition competition
    ) {

        if (competition == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition cannot be null."
            );
        }

        if (competition.getName() == null
                || competition.getName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition name is required."
            );
        }

        if (competition.getMinAge() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum age cannot be negative."
            );
        }

        if (competition.getAllowedGender() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Competition gender is required."
            );
        }

        // Validate Slalom competition

        if (competition instanceof SlalomCompetition slalom) {

            validateSlalomConfiguration(slalom);
        }

        // Validate Biathlon competition

        else if (
                competition instanceof BiathlonCompetition biathlon
        ) {

            validateBiathlonConfiguration(biathlon);
        }

        else {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported competition type."
            );
        }
    }

    // ==========================================
    // VALIDATE SLALOM CONFIGURATION
    // ==========================================

    private void validateSlalomConfiguration(
            SlalomCompetition competition
    ) {

        if (competition.getFinalistCounts() == null
                || competition.getFinalistCounts() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one finalist is required."
            );
        }
    }

    // ==========================================
    // UPDATE SLALOM CONFIGURATION
    // ==========================================

    private void updateSlalomConfiguration(
            SlalomCompetition existing,
            SlalomCompetition updated,
            boolean started
    ) {

        boolean finalistCountChanged = !Objects.equals(
                existing.getFinalistCounts(),
                updated.getFinalistCounts()
        );

        if (started && finalistCountChanged) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The number of finalists cannot be changed "
                            + "after Slalom results have been recorded."
            );
        }

        existing.setFinalistCounts(
                updated.getFinalistCounts()
        );
    }

    // ==========================================
    // VALIDATE BIATHLON CONFIGURATION
    // ==========================================

    private void validateBiathlonConfiguration(
            BiathlonCompetition competition
    ) {

        if (competition.getLaps() == null
                || competition.getLaps() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Biathlon competition must have at least one lap."
            );
        }

        if (competition.getShootingStages() == null
                || competition.getShootingStages() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Biathlon competition must have at least one shooting stage."
            );
        }

        if (competition.getShotsPerStage() == null
                || competition.getShotsPerStage() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Each shooting stage must have at least one shot."
            );
        }

        if (competition.getShootingStages()
                > competition.getLaps()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shooting stages cannot exceed the number of laps."
            );
        }

        long totalShots =
                (long) competition.getShootingStages()
                        * competition.getShotsPerStage();

        if (totalShots > Integer.MAX_VALUE / 60L) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The shooting configuration exceeds "
                            + "the supported penalty range."
            );
        }
    }

    // ==========================================
    // UPDATE BIATHLON CONFIGURATION
    // ==========================================

    private void updateBiathlonConfiguration(
            BiathlonCompetition existing,
            BiathlonCompetition updated,
            boolean started
    ) {

        boolean lapsChanged = !Objects.equals(
                existing.getLaps(),
                updated.getLaps()
        );

        boolean shootingStagesChanged = !Objects.equals(
                existing.getShootingStages(),
                updated.getShootingStages()
        );

        boolean shotsPerStageChanged = !Objects.equals(
                existing.getShotsPerStage(),
                updated.getShotsPerStage()
        );

        boolean configurationChanged =
                lapsChanged
                        || shootingStagesChanged
                        || shotsPerStageChanged;

        if (!configurationChanged) {
            return;
        }

        boolean alreadyConfigured =
                existing.getShootingStages() != null
                        && existing.getShotsPerStage() != null;

        // Protect existing configuration

        if (started && (alreadyConfigured || lapsChanged)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot change the Biathlon configuration "
                            + "after results have been recorded."
            );
        }

        // Support older competitions with missing configuration

        if (started) {

            var results = biathlonResultRepository
                    .findByCompetitionId(existing.getId());

            for (var result : results) {

                int completedLaps = result.getLaps() == null
                        ? updated.getLaps()
                        : result.getLaps();

                if (completedLaps < 0
                        || completedLaps > updated.getLaps()) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Existing result contains an invalid "
                                    + "number of laps."
                    );
                }

                if (Boolean.TRUE.equals(result.getFinished())
                        && completedLaps != updated.getLaps()) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A finished athlete must complete all laps."
                    );
                }

                int possibleShots =
                        updated.calculatePossibleShots(
                                completedLaps
                        );

                if (result.getMisses() != null
                        && result.getMisses() > possibleShots) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Existing missed shots exceed the possible "
                                    + "shots for this configuration."
                    );
                }

                result.setTotalShots(possibleShots);
            }
        }

        // Apply configuration

        existing.setLaps(
                updated.getLaps()
        );

        existing.setShootingStages(
                updated.getShootingStages()
        );

        existing.setShotsPerStage(
                updated.getShotsPerStage()
        );
    }
}