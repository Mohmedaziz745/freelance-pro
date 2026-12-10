package tn.freelance.mission.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.freelance.mission.dto.*;
import tn.freelance.mission.service.MissionService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/missions")
@RequiredArgsConstructor
@Tag(name = "Missions", description = "Mission management with automatic freelancer matching via gRPC")
public class MissionController {

    private final MissionService missionService;

    @PostMapping
    @Operation(summary = "Create a mission and get matched freelancers (gRPC call to matching-service)")
    public ResponseEntity<MissionResponse> create(@Valid @RequestBody MissionRequest request) {
        MissionResponse created = missionService.createMission(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List all missions")
    public ResponseEntity<List<MissionResponse>> findAll() {
        return ResponseEntity.ok(missionService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a mission by ID")
    public ResponseEntity<MissionResponse> findById(@PathVariable String id) {
        return ResponseEntity.ok(missionService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a mission")
    public ResponseEntity<MissionResponse> update(
            @PathVariable String id,
            @Valid @RequestBody MissionRequest request) {
        return ResponseEntity.ok(missionService.updateMission(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a mission")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        missionService.deleteMission(id);
        return ResponseEntity.noContent().build();  // 204
    }

    // ── Propositions sub-resource ────────────────────────────────────────────

    @PostMapping("/{id}/propositions")
    @Operation(summary = "Submit a proposition for a mission")
    public ResponseEntity<PropositionResponse> submitProposition(
            @PathVariable String id,
            @Valid @RequestBody PropositionRequest request) {
        PropositionResponse created = missionService.submitProposition(id, request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath()
                .path("/api/v1/propositions/{pid}")
                .buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}/propositions")
    @Operation(summary = "Get all propositions for a mission")
    public ResponseEntity<List<PropositionResponse>> getPropositions(@PathVariable String id) {
        return ResponseEntity.ok(missionService.getPropositions(id));
    }
}
