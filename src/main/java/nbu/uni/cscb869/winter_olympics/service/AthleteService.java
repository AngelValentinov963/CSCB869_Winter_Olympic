package nbu.uni.cscb869.winter_olympics.service;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.dto.AthleteCreateDTO;
import nbu.uni.cscb869.winter_olympics.dto.AthleteUpdateDTO;

import java.util.List;

public interface AthleteService {

    Athlete create(AthleteCreateDTO dto);

    Athlete update(Long id, AthleteUpdateDTO dto);

    void delete(Long id);

    Athlete findById(Long id);

    List<Athlete> findAll();

    List<Athlete> findByCountry(String country);

    Athlete findByKeycloakId(String keycloakId);

    List<Long> getRegisteredCompetitionIds(Long athleteId);
}