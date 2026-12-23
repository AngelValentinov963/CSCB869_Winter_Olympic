package nbu.uni.cscb869.winter_olympics.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import nbu.uni.cscb869.winter_olympics.dto.SlalomParticipantDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomRunDTO;
import nbu.uni.cscb869.winter_olympics.dto.SlalomResultDTO;

import nbu.uni.cscb869.winter_olympics.service.SlalomService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/slalom")
@RequiredArgsConstructor
public class SlalomApiController {

    private final SlalomService slalomService;

    // ==========================================
    // GET REGISTERED PARTICIPANTS
    // ==========================================

    @GetMapping("/competitions/{competitionId}/participants")
    public ResponseEntity<List<SlalomParticipantDTO>> getParticipants(
            @PathVariable Long competitionId
    ) {

        return ResponseEntity.ok(
                slalomService.getParticipants(competitionId)
        );
    }

    // ==========================================
    // SUBMIT OR UPDATE FIRST RUN
    // ==========================================

    @PutMapping("/first-run")
    public ResponseEntity<Void> submitFirstRun(
            @Valid @RequestBody SlalomRunDTO dto
    ) {

        slalomService.submitFirstRun(dto);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // GET SECOND RUN STARTING ORDER
    // ==========================================

    @GetMapping("/competitions/{competitionId}/second-run-order")
    public ResponseEntity<List<Long>> getSecondRunStartOrder(
            @PathVariable Long competitionId
    ) {

        return ResponseEntity.ok(
                slalomService.getSecondRunStartOrder(
                        competitionId
                )
        );
    }

    // ==========================================
    // SUBMIT OR UPDATE SECOND RUN
    // ==========================================

    @PutMapping("/second-run")
    public ResponseEntity<Void> submitSecondRun(
            @Valid @RequestBody SlalomRunDTO dto
    ) {

        slalomService.submitSecondRun(dto);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // GET FINAL RANKING
    // ==========================================

    @GetMapping("/competitions/{competitionId}/ranking")
    public ResponseEntity<List<SlalomResultDTO>> getFinalRanking(
            @PathVariable Long competitionId
    ) {

        return ResponseEntity.ok(
                slalomService.getFinalRanking(
                        competitionId
                )
        );
    }
}