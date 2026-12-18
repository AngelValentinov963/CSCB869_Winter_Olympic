package nbu.uni.cscb869.winter_olympics.service;

import nbu.uni.cscb869.winter_olympics.dto.SlalomRunDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomResultDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomParticipantDTO;

import java.util.List;

public interface SlalomService {

    List<SlalomParticipantDTO> getParticipants(Long competitionId);

    void submitFirstRun(SlalomRunDTO dto);

    List<Long> getSecondRunStartOrder(Long competitionId);

    void submitSecondRun(SlalomRunDTO dto);

    List<SlalomResultDTO> getFinalRanking(Long competitionId);
}