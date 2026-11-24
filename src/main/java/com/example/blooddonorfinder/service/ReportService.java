package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.ReportCreateRequest;
import com.example.blooddonorfinder.dto.ReportResponse;
import com.example.blooddonorfinder.dto.ReportStatusUpdateRequest;
import com.example.blooddonorfinder.dto.ReportModerationRequest;
import com.example.blooddonorfinder.dto.ReportModerationActionResponse;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Report;
import com.example.blooddonorfinder.entity.ReportModerationAction;
import com.example.blooddonorfinder.entity.ReportModerationActionType;
import com.example.blooddonorfinder.entity.ReportModerationStatus;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.ReportRepository;
import com.example.blooddonorfinder.repository.ReportModerationActionRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final BloodRequestRepository bloodRequestRepository;
    private final CurrentUserService currentUserService;
    private final ReportModerationActionRepository actionRepository;

    public ReportService(ReportRepository reportRepository,
                          UserRepository userRepository,
                          BloodRequestRepository bloodRequestRepository,
                          CurrentUserService currentUserService,
                          ReportModerationActionRepository actionRepository) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.bloodRequestRepository = bloodRequestRepository;
        this.currentUserService = currentUserService;
        this.actionRepository = actionRepository;
    }

    @Transactional
    @PreAuthorize("isAuthenticated()")
    public ReportResponse create(ReportCreateRequest request) {
        if (request == null) {
            throw new InvalidOperationException("Report details are required");
        }
        if (request.reportedUserId() == null && request.bloodRequestId() == null) {
            throw new InvalidOperationException("A report must identify a user or blood request");
        }
        User reporter = currentUserService.requireCurrentUser();
        User reportedUser = findUser(request.reportedUserId());
        BloodRequest bloodRequest = findRequest(request.bloodRequestId());
        return toResponse(reportRepository.save(new Report(reporter, reportedUser, bloodRequest, request.reason())));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReportResponse> unresolved() {
        return reportRepository.findByResolvedFalseOrderByCreatedAtAsc()
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReportResponse> listAll() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ReportResponse updateStatus(Long reportId, ReportStatusUpdateRequest request) {
        if (request == null) {
            throw new InvalidOperationException("Report status is required");
        }
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ResourceNotFoundException("Report", reportId));
        report.moderate(request.resolved() ? ReportModerationStatus.RESOLVED : ReportModerationStatus.PENDING,
            currentUserService.requireCurrentUser(), "Legacy status update");
        return toResponse(reportRepository.save(report));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ReportResponse moderate(Long reportId, ReportModerationRequest request) {
        if (request == null || request.status() == ReportModerationStatus.PENDING) {
            throw new InvalidOperationException("A report must be resolved or dismissed during moderation");
        }
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ResourceNotFoundException("Report", reportId));
        User reviewer = currentUserService.requireCurrentUser();
        report.moderate(request.status(), reviewer, request.reason().trim());
        reportRepository.save(report);
        actionRepository.save(new ReportModerationAction(report, reviewer,
            request.status() == ReportModerationStatus.RESOLVED ? ReportModerationActionType.RESOLVED : ReportModerationActionType.DISMISSED,
            request.reason().trim()));
        if (request.suspendReportedUser()) {
            User target = report.getReportedUser();
            if (target == null) throw new InvalidOperationException("Only reports against a user can suspend an account");
            if (target.getId().equals(reviewer.getId())) throw new InvalidOperationException("Administrators cannot suspend their own account");
            target.changeActiveState(false, reviewer, "Suspended during report moderation: " + request.reason().trim());
            userRepository.save(target);
            actionRepository.save(new ReportModerationAction(report, reviewer,
                ReportModerationActionType.SUSPENDED_REPORTED_USER, request.reason().trim()));
        }
        return toResponse(report);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReportModerationActionResponse> history(Long reportId) {
        if (!reportRepository.existsById(reportId)) throw new ResourceNotFoundException("Report", reportId);
        return actionRepository.findByReportIdOrderByCreatedAtAsc(reportId).stream()
            .map(action -> new ReportModerationActionResponse(action.getId(), action.getReviewer().getId(), action.getAction(), action.getReason(), action.getCreatedAt())).toList();
    }

    private User findUser(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Reported user", userId));
    }

    private BloodRequest findRequest(Long requestId) {
        if (requestId == null) {
            return null;
        }
        return bloodRequestRepository.findById(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Blood request", requestId));
    }

    private ReportResponse toResponse(Report report) {
        return new ReportResponse(
            report.getId(), report.getReporter().getId(),
            report.getReportedUser() == null ? null : report.getReportedUser().getId(),
            report.getBloodRequest() == null ? null : report.getBloodRequest().getId(),
            report.getReason(), report.isResolved(), report.getCreatedAt());
    }
}
