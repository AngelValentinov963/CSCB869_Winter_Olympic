package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Olympic;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;
import nbu.uni.cscb869.winter_olympics.data.entity.Competition.Competition;
import nbu.uni.cscb869.winter_olympics.data.entity.Result.Result;

import nbu.uni.cscb869.winter_olympics.data.repository.CompetitionRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ResultRepository;

import nbu.uni.cscb869.winter_olympics.dto.AthleteDTO;
import nbu.uni.cscb869.winter_olympics.dto.CompetitionDTO;
import nbu.uni.cscb869.winter_olympics.dto.CountryMedalDTO;

import nbu.uni.cscb869.winter_olympics.service.StatisticsService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class StatisticsServiceImpl implements StatisticsService {

    private final CompetitionRepository competitionRepository;
    private final ResultRepository resultRepository;

    public StatisticsServiceImpl(
            CompetitionRepository competitionRepository,
            ResultRepository resultRepository
    ) {
        this.competitionRepository = competitionRepository;
        this.resultRepository = resultRepository;
    }

    // ==========================================
    // GET ALL COMPETITIONS
    // ==========================================

    @Override
    public List<CompetitionDTO> getAllCompetitions() {

        return competitionRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    // ==========================================
    // GET COUNTRY MEDAL TABLE
    // ==========================================

    @Override
    public List<CountryMedalDTO> getMedalTable() {

        Map<String, CountryMedalDTO> medalMap =
                new HashMap<>();

        List<Competition> competitions =
                competitionRepository.findAll();

        List<Result> allResults =
                resultRepository.findAll();

        for (Competition competition : competitions) {

            List<Result> ranking =
                    getCompletedResultsForCompetition(
                            competition.getId(),
                            allResults
                    );

            int medalPlaces = Math.min(3, ranking.size());

            for (int i = 0; i < medalPlaces; i++) {

                Athlete athlete = ranking.get(i).getAthlete();

                if (athlete == null
                        || athlete.getCountry() == null
                        || athlete.getCountry().isBlank()) {

                    continue;
                }

                String country = athlete.getCountry().trim();

                CountryMedalDTO countryMedals =
                        medalMap.computeIfAbsent(
                                country,
                                CountryMedalDTO::new
                        );

                switch (i) {

                    case 0 -> countryMedals.addGold();

                    case 1 -> countryMedals.addSilver();

                    case 2 -> countryMedals.addBronze();
                }
            }
        }

        // Convert map to list

        List<CountryMedalDTO> medalTable =
                new ArrayList<>(medalMap.values());

        // Sort by gold, silver, bronze and country name

        medalTable.sort(

                Comparator
                        .comparingInt(CountryMedalDTO::getGold)
                        .reversed()

                        .thenComparing(
                                Comparator
                                        .comparingInt(
                                                CountryMedalDTO::getSilver
                                        )
                                        .reversed()
                        )

                        .thenComparing(
                                Comparator
                                        .comparingInt(
                                                CountryMedalDTO::getBronze
                                        )
                                        .reversed()
                        )

                        .thenComparing(
                                CountryMedalDTO::getCountry,
                                String.CASE_INSENSITIVE_ORDER
                        )
        );

        // Assign ranking positions

        int currentRank = 0;

        CountryMedalDTO previous = null;

        for (int i = 0; i < medalTable.size(); i++) {

            CountryMedalDTO current = medalTable.get(i);

            if (previous == null
                    || current.getGold() != previous.getGold()
                    || current.getSilver() != previous.getSilver()
                    || current.getBronze() != previous.getBronze()) {

                currentRank = i + 1;
            }

            current.setRank(currentRank);

            previous = current;
        }

        return medalTable;
    }

    // ==========================================
    // AVERAGE AGE OF PARTICIPANTS
    // ==========================================

    @Override
    public double getAverageAge() {

        Map<Long, Athlete> athletes = new LinkedHashMap<>();

        List<Competition> competitions =
                competitionRepository.findAll();

        // Collect unique athletes

        for (Competition competition : competitions) {

            if (competition.getParticipations() == null) {
                continue;
            }

            for (Participation participation :
                    competition.getParticipations()) {

                Athlete athlete = participation.getAthlete();

                if (athlete != null
                        && athlete.getId() != null) {

                    athletes.putIfAbsent(
                            athlete.getId(),
                            athlete
                    );
                }
            }
        }

        LocalDate referenceDate =
                getOlympicDate(competitions);

        // Calculate average age

        return athletes.values()
                .stream()

                .filter(athlete ->
                        athlete.getBirthDate() != null
                )

                .filter(athlete ->
                        !athlete.getBirthDate().isAfter(referenceDate)
                )

                .mapToInt(athlete ->
                        calculateAge(
                                athlete.getBirthDate(),
                                referenceDate
                        )
                )

                .average()
                .orElse(0.0);
    }

    // ==========================================
    // YOUNGEST MEDALIST
    // ==========================================

    @Override
    public AthleteDTO getYoungestMedalist() {

        List<Competition> competitions =
                competitionRepository.findAll();

        LocalDate referenceDate =
                getOlympicDate(competitions);

        return getMedalists(competitions)
                .stream()

                .filter(athlete ->
                        athlete.getBirthDate() != null
                )

                .filter(athlete ->
                        !athlete.getBirthDate().isAfter(referenceDate)
                )

                .max(
                        Comparator.comparing(
                                Athlete::getBirthDate
                        )
                )

                .map(athlete ->
                        toDTO(athlete, referenceDate)
                )

                .orElse(null);
    }

    // ==========================================
    // OLDEST MEDALIST
    // ==========================================

    @Override
    public AthleteDTO getOldestMedalist() {

        List<Competition> competitions =
                competitionRepository.findAll();

        LocalDate referenceDate =
                getOlympicDate(competitions);

        return getMedalists(competitions)
                .stream()

                .filter(athlete ->
                        athlete.getBirthDate() != null
                )

                .filter(athlete ->
                        !athlete.getBirthDate().isAfter(referenceDate)
                )

                .min(
                        Comparator.comparing(
                                Athlete::getBirthDate
                        )
                )

                .map(athlete ->
                        toDTO(athlete, referenceDate)
                )

                .orElse(null);
    }

    // ==========================================
    // GET COMPLETED COMPETITION RESULTS
    // ==========================================

    private List<Result> getCompletedResultsForCompetition(
            Long competitionId,
            List<Result> allResults
    ) {

        return allResults.stream()

                // Select results for the current competition

                .filter(result ->
                        result.getCompetition() != null
                                && Objects.equals(
                                result.getCompetition().getId(),
                                competitionId
                        )
                )

                // Exclude missing athletes

                .filter(result ->
                        result.getAthlete() != null
                )

                // Exclude DNF athletes

                .filter(result ->
                        Boolean.TRUE.equals(
                                result.getFinished()
                        )
                )

                // Exclude missing final times

                .filter(result ->
                        result.getFinalTime() != null
                )

                // Sort by fastest final time

                .sorted(
                        Comparator
                                .comparing(Result::getFinalTime)
                                .thenComparing(
                                        result ->
                                                result.getAthlete().getId()
                                )
                )

                .toList();
    }

    // ==========================================
    // GET ALL UNIQUE MEDALISTS
    // ==========================================

    private List<Athlete> getMedalists(
            List<Competition> competitions
    ) {

        Map<Long, Athlete> medalists =
                new LinkedHashMap<>();

        List<Result> allResults =
                resultRepository.findAll();

        for (Competition competition : competitions) {

            List<Result> ranking =
                    getCompletedResultsForCompetition(
                            competition.getId(),
                            allResults
                    );

            int medalPlaces = Math.min(3, ranking.size());

            for (int i = 0; i < medalPlaces; i++) {

                Athlete athlete = ranking.get(i).getAthlete();

                if (athlete != null
                        && athlete.getId() != null) {

                    medalists.putIfAbsent(
                            athlete.getId(),
                            athlete
                    );
                }
            }
        }

        return List.copyOf(medalists.values());
    }

    // ==========================================
    // GET OLYMPIC REFERENCE DATE
    // ==========================================

    private LocalDate getOlympicDate(
            List<Competition> competitions
    ) {

        return competitions.stream()

                .map(Competition::getOlympic)

                .filter(Objects::nonNull)

                .map(Olympic::getYear)

                .filter(Objects::nonNull)

                .map(java.time.LocalDateTime::toLocalDate)

                .findFirst()

                .orElse(LocalDate.now());
    }

    // ==========================================
    // CALCULATE ATHLETE AGE
    // ==========================================

    private int calculateAge(
            LocalDate birthDate,
            LocalDate referenceDate
    ) {

        return Period.between(
                birthDate,
                referenceDate
        ).getYears();
    }

    // ==========================================
    // CONVERT COMPETITION TO DTO
    // ==========================================

    private CompetitionDTO convertToDTO(
            Competition competition
    ) {

        CompetitionDTO dto = new CompetitionDTO();

        dto.setId(competition.getId());

        dto.setName(competition.getName());

        dto.setMinAge(competition.getMinAge());

        if (competition.getAllowedGender() != null) {

            dto.setAllowedGender(
                    competition.getAllowedGender().name()
            );
        }

        return dto;
    }

    // ==========================================
    // CONVERT ATHLETE TO DTO
    // ==========================================

    private AthleteDTO toDTO(
            Athlete athlete,
            LocalDate referenceDate
    ) {

        AthleteDTO dto = new AthleteDTO();

        dto.setId(athlete.getId());

        dto.setFirstName(athlete.getFirstName());

        dto.setLastName(athlete.getLastName());

        dto.setCountry(athlete.getCountry());

        // Calculate age at the Olympic Games

        if (athlete.getBirthDate() != null) {

            dto.setAge(
                    calculateAge(
                            athlete.getBirthDate(),
                            referenceDate
                    )
            );
        }

        return dto;
    }
}