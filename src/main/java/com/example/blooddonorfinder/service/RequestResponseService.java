package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.RequestResponseCreateRequest;
import com.example.blooddonorfinder.dto.RequestResponseResponse;
import com.example.blooddonorfinder.dto.RequestResponseUpdateRequest;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@Service
public class RequestResponseService {

    private final RequestResponseRepository responseRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final DonorRepository donorRepository;
    private final CurrentUserService currentUserService;

    public RequestResponseService(RequestResponseRepository responseRepository,
                                  BloodRequestRepository bloodRequestRepository,
                                  DonorRepository donorRepository,
                                  CurrentUserService currentUserService) {
        this.responseRepository = responseRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.donorRepository = donorRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public RequestResponseResponse create(RequestResponseCreateRequest request) {
        if (request == null || request.bloodRequestId() == null) {
            throw new InvalidOperationException("Blood request id is required");
        }
        return createWithStatus(request.bloodRequestId(), request.message(), ResponseStatus.PENDING);
    }

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public RequestResponseResponse respond(Long bloodRequestId, String message, ResponseStatus decision) {
        if (decision != ResponseStatus.ACCEPTED && decision != ResponseStatus.DECLINED) {
            throw new InvalidOperationException("A donor response must be accepted or declined");
        }
        return createWithStatus(bloodRequestId, message, decision);
    }

    private RequestResponseResponse createWithStatus(Long bloodRequestId, String message, ResponseStatus status) {
        if (bloodRequestId == null) {
            throw new InvalidOperationException("Blood request id is required");
        }
        // Serializes response creation for a request; the unique key remains the database backstop.
        BloodRequest bloodRequest = getRequestForUpdate(bloodRequestId);
        if (bloodRequest.getStatus() != RequestStatus.OPEN
            && bloodRequest.getStatus() != RequestStatus.PARTIALLY_FULFILLED) {
            throw new InvalidOperationException("Responses are accepted only for active requests");
        }
        Donor donor = donorRepository.findByUserId(currentUserService.requireCurrentUser().getId())
            .orElseThrow(() -> new InvalidOperationException("Create a donor profile before responding"));
        if (responseRepository.existsByBloodRequestIdAndDonorId(bloodRequestId, donor.getId())) {
            throw new DuplicateResourceException("Donor has already responded to this request");
        }
        RequestResponse response = new RequestResponse(bloodRequest, donor, message);
        response.setStatus(status);
        return toResponse(responseRepository.save(response));
    }

    @Transactional
    @PreAuthorize("@authorizationService.isResponseOwnerOrAdmin(#responseId, authentication)")
    public RequestResponseResponse updateStatus(Long responseId, RequestResponseUpdateRequest request) {
        if (request == null || request.status() == null) {
            throw new InvalidOperationException("Response status is required");
        }
        RequestResponse response = getEntityForUpdate(responseId);
        ensureTransition(response.getStatus(), request.status());
        response.setStatus(request.status());
        return toResponse(responseRepository.save(response));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isResponseOwnerOrAdmin(#responseId, authentication)")
    public RequestResponseResponse get(Long responseId) {
        return toResponse(getEntity(responseId));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("@authorizationService.isRequestOwnerAdminOrAssignedHospitalStaff(#requestId, authentication)")
    public List<RequestResponseResponse> findForRequest(Long requestId) {
        if (requestId == null) {
            throw new InvalidOperationException("Blood request id is required");
        }
        return responseRepository.findByBloodRequestId(requestId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("isAuthenticated()")
    public List<RequestResponseResponse> findForCurrentDonor() {
        Donor donor = donorRepository.findByUserId(currentUserService.requireCurrentUser().getId())
            .orElseThrow(() -> new InvalidOperationException("Create a donor profile before viewing responses"));
        return responseRepository.findByDonorIdOrderByRespondedAtDesc(donor.getId())
            .stream().map(this::toResponse).toList();
    }

    private BloodRequest getRequest(Long requestId) {
        return bloodRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
    }

    private BloodRequest getRequestForUpdate(Long requestId) {
        return bloodRequestRepository.findByIdForUpdate(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
    }

    private RequestResponse getEntity(Long responseId) {
        if (responseId == null) {
            throw new InvalidOperationException("Response id is required");
        }
        return responseRepository.findById(responseId)
            .orElseThrow(() -> new ResourceNotFoundException("Request response", responseId));
    }

    private RequestResponse getEntityForUpdate(Long responseId) {
        if (responseId == null) {
            throw new InvalidOperationException("Response id is required");
        }
        return responseRepository.findByIdForUpdate(responseId)
            .orElseThrow(() -> new ResourceNotFoundException("Request response", responseId));
    }

    private void ensureTransition(ResponseStatus current, ResponseStatus target) {
        boolean valid = false;
        if (current == ResponseStatus.PENDING) {
            valid = target == ResponseStatus.ACCEPTED
                || target == ResponseStatus.DECLINED
                || target == ResponseStatus.WITHDRAWN;
        } else if (current == ResponseStatus.ACCEPTED) {
            valid = target == ResponseStatus.COMPLETED
                || target == ResponseStatus.WITHDRAWN;
        }
        if (!valid) {
            throw new InvalidOperationException(
                "Invalid response status transition: " + current + " -> " + target);
        }
    }

    private RequestResponseResponse toResponse(RequestResponse response) {
        return new RequestResponseResponse(
            response.getId(),
            response.getBloodRequest().getId(),
            response.getDonor().getId(),
            response.getStatus(),
            response.getMessage(),
            response.getRespondedAt());
    }
}
