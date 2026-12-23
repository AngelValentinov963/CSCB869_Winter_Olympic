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

    public CompetitionServiceImpl(
            CompetitionRepository competitionRepository,
            AthleteRepository athleteRepository,
            ParticipationRepository participationRepository,
            OlympicRepository olympicRepository,
            BiathlonResultRepository biathlonResultRepository
    ) {
        this.competitionRepository = competitionRepository;
        this.athleteRepository = athleteRepository;
        this.participationRepository = participationRepository;
        this.olympicRepository = olympicRepository;
        this.biathlonResultRepository = biathlonResultRepository;
    }

    // ==========================================
    // CREATE COMPETITION
    // ==========================================

    @Override
    public Competition create(Competition competition) {

        validateCompetition(competition);

        Olympic olympic = resolveOlympic(competition);

        competition.setId(null);
        competition.setName(competition.getName().trim());
        competition.setOlympic(olympic);
        competition.setParticipations(new ArrayList<>());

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

        // Update Slalom-specific fields

        if (
                existingCompetition instanceof SlalomCompetition existingSlalom
                        && updatedCompetition instanceof SlalomCompetition updatedSlalom
        ) {

            existingSlalom.setFinalistCounts(
                    updatedSlalom.getFinalistCounts()
            );

        }

        // Update Biathlon-specific fields

        else if (
                existingCompetition instanceof BiathlonCompetition existingBiathlon
                        && updatedCompetition instanceof BiathlonCompetition updatedBiathlon
        ) {

            updateBiathlonConfiguration(
                    existingBiathlon,
                    updatedBiathlon
            );

        }

        // Prevent changing the competition type

        else {

            throw new IllegalArgumentException(
                    "Competition type cannot be changed."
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

        return competitionRepository.save(existingCompetition);
    }

    // ==========================================
    // GET COMPETITION BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Competition getById(Long id) {

        return competitionRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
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

        Athlete athlete = athleteRepository.findById(athleteId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Athlete with ID "
                                        + athleteId
                                        + " does not exist."
                        )
                );

        // Validate age and gender

        if (!validateAthlete(competitionId, athlete)) {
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

        if (athlete == null
                || athlete.getBirthDate() == null
                || athlete.getGender() == null) {

            return false;
        }

        Competition competition = getById(competitionId);

        // Validate gender

        if (athlete.getGender()
                != competition.getAllowedGender()) {

            return false;
        }

        // Determine the reference date

        LocalDate referenceDate = LocalDate.now();

        if (competition.getOlympic() != null
                && competition.getOlympic().getYear() != null) {

            referenceDate = competition.getOlympic()
                    .getYear()
                    .toLocalDate();
        }

        // Validate birth date

        if (athlete.getBirthDate().isAfter(referenceDate)) {
            return false;
        }

        // Calculate age at the Olympic event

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

        competitionRepository.delete(competition);
    }

    // ==========================================
    // RESOLVE OLYMPIC ENTITY
    // ==========================================

    private Olympic resolveOlympic(Competition competition) {

        if (competition.getOlympic() == null
                || competition.getOlympic().getId() == null) {

            throw new IllegalArgumentException(
                    "Olympic Games are required."
            );
        }

        Long olympicId = competition.getOlympic().getId();

        return olympicRepository.findById(olympicId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Olympic Games with ID "
                                        + olympicId
                                        + " do not exist."
                        )
                );
    }

    // ==========================================
    // VALIDATE COMPETITION
    // ==========================================

    private void validateCompetition(Competition competition) {

        if (competition == null) {

            throw new IllegalArgumentException(
                    "Competition cannot be null."
            );
        }

        if (competition.getName() == null
                || competition.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Competition name is required."
            );
        }

        if (competition.getMinAge() < 0) {

            throw new IllegalArgumentException(
                    "Minimum age cannot be negative."
            );
        }

        if (competition.getAllowedGender() == null) {

            throw new IllegalArgumentException(
                    "Competition gender is required."
            );
        }

        // Validate Slalom-specific fields

        if (competition instanceof SlalomCompetition slalom) {

            if (slalom.getFinalistCounts() == null
                    || slalom.getFinalistCounts() < 1) {

                throw new IllegalArgumentException(
                        "At least one finalist is required."
                );
            }
        }

        // Validate Biathlon-specific fields

        else if (
                competition instanceof BiathlonCompetition biathlon
        ) {

            validateBiathlonConfiguration(biathlon);
        }

        else {

            throw new IllegalArgumentException(
                    "Unsupported competition type."
            );
        }
    }

    // ==========================================
    // VALIDATE BIATHLON CONFIGURATION
    // ==========================================

    private void validateBiathlonConfiguration(
            BiathlonCompetition competition
    ) {

        // Validate number of laps

        if (competition.getLaps() == null
                || competition.getLaps() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Biathlon competition must have at least one lap."
            );
        }

        // Validate number of shooting stages

        if (competition.getShootingStages() == null
                || competition.getShootingStages() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Biathlon competition must have at least one shooting stage."
            );
        }

        // Validate shots per stage

        if (competition.getShotsPerStage() == null
                || competition.getShotsPerStage() < 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Each shooting stage must have at least one shot."
            );
        }

        // Prevent more shooting stages than laps

        if (competition.getShootingStages()
                > competition.getLaps()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shooting stages cannot exceed the number of laps."
            );
        }

        // Prevent integer overflow when calculating penalties

        long totalShots =
                (long) competition.getShootingStages()
                        * competition.getShotsPerStage();

        if (totalShots > Integer.MAX_VALUE / 60L) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The shooting configuration exceeds the supported penalty range."
            );
        }
    }

    // ==========================================
    // UPDATE BIATHLON CONFIGURATION
    // ==========================================

    private void updateBiathlonConfiguration(
            BiathlonCompetition existing,
            BiathlonCompetition updated
    ) {

        // Check whether the number of laps has changed

        boolean lapsChanged = !Objects.equals(
                existing.getLaps(),
                updated.getLaps()
        );

        // Check whether the shooting stages have changed

        boolean shootingStagesChanged = !Objects.equals(
                existing.getShootingStages(),
                updated.getShootingStages()
        );

        // Check whether the shots per stage have changed

        boolean shotsPerStageChanged = !Objects.equals(
                existing.getShotsPerStage(),
                updated.getShotsPerStage()
        );

        boolean configurationChanged =
                lapsChanged
                        || shootingStagesChanged
                        || shotsPerStageChanged;

        // Nothing needs to be updated

        if (!configurationChanged) {
            return;
        }

        // Retrieve existing competition results

        var results = biathlonResultRepository
                .findByCompetitionId(existing.getId());

        boolean alreadyConfigured =
                existing.getShootingStages() != null
                        && existing.getShotsPerStage() != null;

        // Protect existing results from incompatible changes

        if (!results.isEmpty()
                && (alreadyConfigured || lapsChanged)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot change the Biathlon configuration "
                            + "after results have been recorded."
            );
        }

        // Support older competitions without shooting configuration

        for (var result : results) {

            int completedLaps = result.getLaps() == null
                    ? updated.getLaps()
                    : result.getLaps();

            // Validate completed laps

            if (completedLaps < 0
                    || completedLaps > updated.getLaps()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existing result contains an invalid number of laps."
                );
            }

            // Finished athletes must complete every lap

            if (Boolean.TRUE.equals(result.getFinished())
                    && completedLaps != updated.getLaps()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A finished athlete must complete all laps."
                );
            }

            // Calculate possible shots based on completed laps

            int possibleShots = updated.calculatePossibleShots(
                    completedLaps
            );

            // Validate previously recorded misses

            if (result.getMisses() != null
                    && result.getMisses() > possibleShots) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existing missed shots exceed the possible "
                                + "shots for this configuration."
                );
            }

            // Update existing result

            result.setTotalShots(possibleShots);
        }

        // Apply the new competition configuration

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