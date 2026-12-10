package tn.freelance.mission.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.freelance.mission.dto.ClientRequest;
import tn.freelance.mission.dto.ClientResponse;
import tn.freelance.mission.exception.ConflictException;
import tn.freelance.mission.exception.ResourceNotFoundException;
import tn.freelance.mission.model.Client;
import tn.freelance.mission.repository.ClientRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository clientRepository;

    @Transactional
    public ClientResponse create(ClientRequest request) {
        if (clientRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Client with email " + request.getEmail() + " already exists");
        }
        Client client = Client.builder()
                .name(request.getName())
                .email(request.getEmail())
                .company(request.getCompany())
                .build();
        return toResponse(clientRepository.save(client));
    }

    public List<ClientResponse> findAll() {
        return clientRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public ClientResponse findById(String id) {
        return clientRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + id));
    }

    private ClientResponse toResponse(Client c) {
        return ClientResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .email(c.getEmail())
                .company(c.getCompany())
                .createdAt(c.getCreatedAt())
                .build();
    }
}
