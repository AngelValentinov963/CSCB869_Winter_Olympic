package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Olympic;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.Competition;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.SlalomCompetition;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.BiathlonCompetition;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;

import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.CompetitionRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ParticipationRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.OlympicRepository;

import nbu.uni.cscb869.winter_olympics.service.CompetitionService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class CompetitionServiceImpl implements CompetitionService {

    private final CompetitionRepository competitionRepository;
    private final AthleteRepository athleteRepository;
    private final ParticipationRepository participationRepository;
    private final OlympicRepository olympicRepository;

    public CompetitionServiceImpl(
            CompetitionRepository competitionRepository,
            AthleteRepository athleteRepository,
            ParticipationRepository participationRepository,
            OlympicRepository olympicRepository
    ) {
        this.competitionRepository = competitionRepository;
        this.athleteRepository = athleteRepository;
        this.participationRepository = participationRepository;
        this.olympicRepository = olympicRepository;
    }

    // CREATE COMPETITION

    @Override
    public Competition create(Competition competition) {

        validateCompetition(competition);

        Olympic olympic = resolveOlympic(competition);

        competition.setId(null);
        competition.setOlympic(olympic);
        competition.setParticipations(new ArrayList<>());

        return competitionRepository.save(competition);
    }

    // UPDATE COMPETITION

    @Override
    public Competition update(
            Long id,
            Competition updatedCompetition
    ) {
        validateCompetition(updatedCompetition);

        Competition existingCompetition = getById(id);

        Olympic olympic = resolveOlympic(updatedCompetition);

        if (existingCompetition instanceof SlalomCompetition existingSlalom
                && updatedCompetition instanceof SlalomCompetition updatedSlalom) {

            existingSlalom.setFinalistCounts(
                    updatedSlalom.getFinalistCounts()
            );

        } else if (
                existingCompetition instanceof BiathlonCompetition existingBiathlon
                        && updatedCompetition instanceof BiathlonCompetition updatedBiathlon
        ) {

            existingBiathlon.setLaps(
                    updatedBiathlon.getLaps()
            );

        } else {
            throw new IllegalArgumentException(
                    "Competition type cannot be changed."
            );
        }

        existingCompetition.setName(
                updatedCompetition.getName()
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

    // GET COMPETITION BY ID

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

    // GET ALL COMPETITIONS

    @Override
    @Transactional(readOnly = true)
    public List<Competition> getAll() {

        return competitionRepository.findAll();
    }

    // REGISTER ATHLETE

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

        if (!validateAthlete(competitionId, athlete)) {
            return false;
        }

        boolean alreadyRegistered =
                participationRepository
                        .existsByCompetitionIdAndAthleteId(
                                competitionId,
                                athleteId
                        );

        if (alreadyRegistered) {
            return false;
        }

        Participation participation = new Participation();

        participation.setAthlete(athlete);
        participation.setCompetition(competition);
        participation.setDidNotFinish(false);

        participationRepository.save(participation);

        return true;
    }

    // UNREGISTER ATHLETE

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

    // VALIDATE ATHLETE ELIGIBILITY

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

        // Determine reference date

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

    // DELETE COMPETITION

    @Override
    public void delete(Long id) {

        Competition competition = getById(id);

        competitionRepository.delete(competition);
    }

    // RESOLVE OLYMPIC ENTITY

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

    // VALIDATE COMPETITION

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

            // Validate Biathlon-specific fields

        } else if (
                competition instanceof BiathlonCompetition biathlon
        ) {

            if (biathlon.getLaps() == null
                    || biathlon.getLaps() < 1) {

                throw new IllegalArgumentException(
                        "At least one lap is required."
                );
            }

        } else {

            throw new IllegalArgumentException(
                    "Unsupported competition type."
            );
        }
    }
}