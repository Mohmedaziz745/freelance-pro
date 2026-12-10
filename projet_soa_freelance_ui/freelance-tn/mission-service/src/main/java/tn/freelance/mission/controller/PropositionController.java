package tn.freelance.mission.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.freelance.mission.dto.PropositionResponse;
import tn.freelance.mission.dto.PropositionStatusUpdate;
import tn.freelance.mission.service.MissionService;

@RestController
@RequestMapping("/api/v1/propositions")
@RequiredArgsConstructor
@Tag(name = "Propositions", description = "Accept/reject propositions – triggers SOAP payment")
public class PropositionController {

    private final MissionService missionService;

    @PatchMapping("/{id}")
    @Operation(summary = "Accept or reject a proposition (SOAP call to payment-service on accept)")
    public ResponseEntity<PropositionResponse> updateStatus(
            @PathVariable String id,
            @Valid @RequestBody PropositionStatusUpdate update) {
        return ResponseEntity.ok(missionService.updatePropositionStatus(id, update));
    }
}
