package tn.freelance.mission.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.freelance.mission.client.MatchingGrpcClient;
import tn.freelance.mission.dto.FreelancerRequest;
import tn.freelance.mission.dto.FreelancerResponse;

import java.net.URI;

/**
 * Facade: REST → gRPC. Exposes freelancer registration and lookup
 * via mission-service, which relays calls to matching-service over gRPC.
 */
@RestController
@RequestMapping("/api/v1/freelancers")
@RequiredArgsConstructor
@Tag(name = "Freelancers", description = "Facade delegating to matching-service via gRPC")
public class FreelancerFacadeController {

    private final MatchingGrpcClient matchingGrpcClient;

    @PostMapping
    @Operation(summary = "Register a freelancer (proxied to matching-service via gRPC)")
    public ResponseEntity<FreelancerResponse> register(@Valid @RequestBody FreelancerRequest request) {
        FreelancerResponse created = matchingGrpcClient.registerFreelancer(
                request.getName(), request.getEmail(), request.getSkills());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getFreelancerId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a freelancer profile (proxied to matching-service via gRPC)")
    public ResponseEntity<FreelancerResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(matchingGrpcClient.getFreelancer(id));
    }
}
