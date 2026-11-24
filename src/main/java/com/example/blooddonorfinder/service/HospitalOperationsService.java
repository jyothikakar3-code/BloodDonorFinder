package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.BloodRequestResponse;
import com.example.blooddonorfinder.dto.RequestStatusChangeRequest;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/** Staff workflow that derives hospital scope from the authenticated account. */
@Service
public class HospitalOperationsService {
    private final BloodRequestRepository requests;
    private final CurrentUserService currentUser;
    public HospitalOperationsService(BloodRequestRepository requests, CurrentUserService currentUser) { this.requests = requests; this.currentUser = currentUser; }
    @Transactional(readOnly = true) @PreAuthorize("hasAnyRole('HOSPITAL_STAFF','ADMIN')")
    public List<BloodRequestResponse> requestsForCurrentStaffHospital() {
        User user = currentUser.requireCurrentUser();
        if (user.getRole() != UserRole.HOSPITAL_STAFF || user.getHospital() == null) throw new InvalidOperationException("A hospital staff account with an assigned hospital is required");
        return requests.findByHospitalIdOrderByCreatedAtDesc(user.getHospital().getId()).stream().map(this::toResponse).toList();
    }
    @Transactional @PreAuthorize("hasAnyRole('HOSPITAL_STAFF','ADMIN')")
    public BloodRequestResponse changeStatus(Long requestId, RequestStatusChangeRequest change) {
        if (change == null) throw new InvalidOperationException("Request status is required");
        User user = currentUser.requireCurrentUser();
        BloodRequest request = requests.findByIdForUpdate(requestId).orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
        if (user.getRole() == UserRole.HOSPITAL_STAFF && (user.getHospital() == null || request.getHospital() == null || !user.getHospital().getId().equals(request.getHospital().getId()))) throw new InvalidOperationException("You may only manage requests for your assigned hospital");
        if (!isOperationalTransition(request.getStatus(), change.status())) throw new InvalidOperationException("Invalid request status transition");
        request.setStatus(change.status());
        return toResponse(requests.save(request));
    }
    private boolean isOperationalTransition(RequestStatus from, RequestStatus to) {
        return (from == RequestStatus.OPEN && (to == RequestStatus.PARTIALLY_FULFILLED || to == RequestStatus.FULFILLED || to == RequestStatus.CANCELLED))
            || (from == RequestStatus.PARTIALLY_FULFILLED && (to == RequestStatus.FULFILLED || to == RequestStatus.CANCELLED));
    }
    private BloodRequestResponse toResponse(BloodRequest request) { return new BloodRequestResponse(request.getId(), request.getRequester().getId(), request.getHospital() == null ? null : request.getHospital().getId(), request.getBloodGroup(), request.getUnitsRequired(), request.getUrgency(), request.getStatus(), request.getDescription(), request.getNeededBy(), request.getCreatedAt()); }
}
