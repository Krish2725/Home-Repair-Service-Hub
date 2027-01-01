package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository
    ) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = findOwnerOrThrow(request.ownerId());

        RepairRequest repairRequest = new RepairRequest(
                request.title().trim(),
                request.description().trim(),
                normalizeTags(request.tags()),
                owner
        );

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repairRequestRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        RepairRequest repairRequest = repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request not found"));
        return toResponse(repairRequest);
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request not found"));

        CustomerProfile owner = findOwnerOrThrow(request.ownerId());

        repairRequest.setTitle(request.title().trim());
        repairRequest.setDescription(request.description().trim());
        repairRequest.setTags(normalizeTags(request.tags()));
        repairRequest.setOwner(owner);

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return toResponse(saved);
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request not found"));

        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must not be blank");
            }
            repairRequest.setTitle(request.title().trim());
        }

        if (request.description() != null) {
            if (request.description().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description must not be blank");
            }
            repairRequest.setDescription(request.description().trim());
        }

        if (request.tags() != null) {
            repairRequest.setTags(normalizeTags(request.tags()));
        }

        if (request.ownerId() != null) {
            CustomerProfile owner = findOwnerOrThrow(request.ownerId());
            repairRequest.setOwner(owner);
        }

        RepairRequest saved = repairRequestRepository.save(repairRequest);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag query parameter must not be blank");
        }
        return repairRequestRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found");
        }
        return repairRequestRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private CustomerProfile findOwnerOrThrow(Long ownerId) {
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found"));
    }

    private Set<String> normalizeTags(Set<String> tags) {
        if (tags == null) {
            return new HashSet<>();
        }
        Set<String> normalized = new HashSet<>();
        for (String tag : tags) {
            if (tag == null || tag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags must not contain blank values");
            }
            normalized.add(tag.trim());
        }
        return normalized;
    }

    private RepairRequestResponse toResponse(RepairRequest repairRequest) {
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                Set.copyOf(repairRequest.getTags()),
                repairRequest.getOwner().getId(),
                repairRequest.getOwner().getName()
        );
    }
}
