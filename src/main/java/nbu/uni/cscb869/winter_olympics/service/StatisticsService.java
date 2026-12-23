package nbu.uni.cscb869.winter_olympics.service;

import nbu.uni.cscb869.winter_olympics.dto.AthleteDTO;
import nbu.uni.cscb869.winter_olympics.dto.CompetitionDTO;
import nbu.uni.cscb869.winter_olympics.dto.CountryMedalDTO;

import java.util.List;

public interface StatisticsService {

    List<CompetitionDTO> getAllCompetitions();

    List<CountryMedalDTO> getMedalTable();

    double getAverageAge();

    AthleteDTO getYoungestMedalist();

    AthleteDTO getOldestMedalist();
}