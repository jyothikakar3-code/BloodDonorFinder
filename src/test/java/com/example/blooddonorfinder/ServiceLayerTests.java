package com.example.blooddonorfinder;

import com.example.blooddonorfinder.dto.BloodRequestCreateRequest;
import com.example.blooddonorfinder.dto.DonationCreateRequest;
import com.example.blooddonorfinder.dto.DonorAvailabilityRequest;
import com.example.blooddonorfinder.dto.DonorProfileCreateRequest;
import com.example.blooddonorfinder.dto.DonorSearchRequest;
import com.example.blooddonorfinder.dto.NotificationCreateRequest;
import com.example.blooddonorfinder.dto.ReportCreateRequest;
import com.example.blooddonorfinder.dto.ReportStatusUpdateRequest;
import com.example.blooddonorfinder.dto.RequestResponseCreateRequest;
import com.example.blooddonorfinder.dto.RequestResponseUpdateRequest;
import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.Notification;
import com.example.blooddonorfinder.entity.Report;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.DuplicateResourceException;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.exception.ResourceNotFoundException;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.DonationRepository;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.NotificationRepository;
import com.example.blooddonorfinder.repository.ReportRepository;
import com.example.blooddonorfinder.repository.ReportModerationActionRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import com.example.blooddonorfinder.service.BloodRequestService;
import com.example.blooddonorfinder.service.DonationService;
import com.example.blooddonorfinder.service.DonorSearchService;
import com.example.blooddonorfinder.service.DonorService;
import com.example.blooddonorfinder.service.CurrentUserService;
import com.example.blooddonorfinder.service.NotificationService;
import com.example.blooddonorfinder.service.ReportService;
import com.example.blooddonorfinder.service.RequestResponseService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceLayerTests {

    @Mock
    private DonorRepository donorRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private BloodRequestRepository bloodRequestRepository;

    @Mock
    private RequestResponseRepository responseRepository;

    @Mock
    private DonationRepository donationRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private ReportModerationActionRepository reportActionRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Test
    void createsDonorAndChangesAvailability() {
        DonorService service = new DonorService(donorRepository, userRepository, currentUserService);
        User user = new User("Donor", "donor@example.com", "9000000000", UserRole.USER);
        Donor donor = new Donor(user, BloodGroup.A_POSITIVE, "Bengaluru");
        when(currentUserService.requireCurrentUser()).thenReturn(user);
        when(donorRepository.existsByUserId(any())).thenReturn(false);
        when(donorRepository.save(any(Donor.class))).thenReturn(donor);
        when(donorRepository.findById(1L)).thenReturn(Optional.of(donor));

        var created = service.createProfile(new DonorProfileCreateRequest(BloodGroup.A_POSITIVE, "Bengaluru"));
        var changed = service.changeAvailability(1L,
            new DonorAvailabilityRequest(AvailabilityStatus.PAUSED));

        assertThat(created.bloodGroup()).isEqualTo(BloodGroup.A_POSITIVE);
        assertThat(changed.availabilityStatus()).isEqualTo(AvailabilityStatus.PAUSED);
        verify(donorRepository).save(donor);
    }

    @Test
    void rejectsAvailabilityChangeForMissingDonor() {
        DonorService service = new DonorService(donorRepository, userRepository, currentUserService);
        when(donorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
            () -> service.changeAvailability(99L,
                new DonorAvailabilityRequest(AvailabilityStatus.AVAILABLE)));
    }

    @Test
    void donorSearchMapsOnlySafeSummaryFields() {
        DonorSearchService service = new DonorSearchService(donorRepository);
        User user = new User("Private Donor", "private@example.com", "secret-phone", UserRole.USER);
        Donor donor = new Donor(user, BloodGroup.O_NEGATIVE, "Bengaluru");
        when(donorRepository.search(BloodGroup.O_NEGATIVE, AvailabilityStatus.AVAILABLE, "Bengaluru"))
            .thenReturn(List.of(donor));
        donor.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);

        var results = service.search(new DonorSearchRequest(
            BloodGroup.O_NEGATIVE, AvailabilityStatus.AVAILABLE, " Bengaluru "));

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.fullName()).isEqualTo("Private Donor");
            assertThat(result.city()).isEqualTo("Bengaluru");
            assertThat(result).extracting("donorId", "fullName", "bloodGroup", "availabilityStatus", "city");
        });
    }

    @Test
    void createsAndCancelsBloodRequestButRejectsInvalidUnits() {
        BloodRequestService service = new BloodRequestService(
            bloodRequestRepository, hospitalRepository, donorRepository, currentUserService);
        User requester = new User("Requester", "requester@example.com", null, UserRole.USER);
        BloodRequest request = new BloodRequest(
            requester, null, BloodGroup.B_POSITIVE, 2, UrgencyLevel.HIGH, "Need blood", LocalDate.now());
        when(currentUserService.requireCurrentUser()).thenReturn(requester);
        when(bloodRequestRepository.save(any(BloodRequest.class))).thenReturn(request);
        when(bloodRequestRepository.findById(2L)).thenReturn(Optional.of(request));

        var created = service.create(new BloodRequestCreateRequest(
            null, BloodGroup.B_POSITIVE, 2, UrgencyLevel.HIGH, "Need blood", LocalDate.now()));
        var cancelled = service.cancel(2L);

        assertThat(created.status()).isEqualTo(RequestStatus.OPEN);
        assertThat(cancelled.status()).isEqualTo(RequestStatus.CANCELLED);
        assertThrows(InvalidOperationException.class, () -> service.create(new BloodRequestCreateRequest(
            null, BloodGroup.B_POSITIVE, 0, UrgencyLevel.HIGH, null, LocalDate.now())));
    }

    @Test
    void preventsDuplicateResponsesAndRejectsInvalidTransitions() {
        RequestResponseService service = new RequestResponseService(
            responseRepository, bloodRequestRepository, donorRepository, currentUserService);
        BloodRequest request = new BloodRequest(
            new User("Requester", "requester@example.com", null, UserRole.USER),
            null, BloodGroup.AB_POSITIVE, 1, UrgencyLevel.MEDIUM, null, LocalDate.now());
        Donor donor = new Donor(
            new User("Donor", "donor@example.com", null, UserRole.USER),
            BloodGroup.AB_POSITIVE, "Bengaluru");
        RequestResponse response = new RequestResponse(request, donor, "I can help");
        when(bloodRequestRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(currentUserService.requireCurrentUser()).thenReturn(donor.getUser());
        when(donorRepository.findByUserId(any())).thenReturn(Optional.of(donor));
        when(responseRepository.existsByBloodRequestIdAndDonorId(any(), any())).thenReturn(false, true);
        when(responseRepository.save(any(RequestResponse.class))).thenReturn(response);
        when(responseRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(response));

        service.create(new RequestResponseCreateRequest(1L, "I can help"));
        assertThrows(DuplicateResourceException.class,
            () -> service.create(new RequestResponseCreateRequest(1L, "Again")));
        service.updateStatus(3L, new RequestResponseUpdateRequest(ResponseStatus.ACCEPTED));
        assertThrows(InvalidOperationException.class,
            () -> service.updateStatus(3L, new RequestResponseUpdateRequest(ResponseStatus.DECLINED)));
    }

    @Test
    void validatesDonationDateAndUpdatesDonorHistory() {
        DonationService service = new DonationService(
            donationRepository, donorRepository, bloodRequestRepository, hospitalRepository, currentUserService, responseRepository);
        Hospital hospital = new Hospital("City", "Address", "Bengaluru", null, null);
        User staff = new User("Staff", "staff@example.com", null, UserRole.HOSPITAL_STAFF);
        staff.setHospital(hospital);
        Donor donor = new Donor(
            new User("Donor", "donor@example.com", null, UserRole.USER),
            BloodGroup.O_POSITIVE, "Bengaluru");
        BloodRequest request = new BloodRequest(new User("Requester", "requester2@example.com", null, UserRole.USER), hospital,
            BloodGroup.O_POSITIVE, 1, UrgencyLevel.HIGH, "Need", LocalDate.now());
        when(donorRepository.findById(4L)).thenReturn(Optional.of(donor));
        when(currentUserService.requireCurrentUser()).thenReturn(staff);
        when(bloodRequestRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(request));
        when(responseRepository.existsByBloodRequestIdAndDonorIdAndStatus(any(), any(), any())).thenReturn(true);
        when(donationRepository.existsByDonorIdAndBloodRequestId(any(), any())).thenReturn(false);
        when(donationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var donation = service.record(new DonationCreateRequest(
            4L, 9L, null, LocalDate.now(), 1, "Completed"));

        assertThat(donation.unitsDonated()).isEqualTo(1);
        assertThat(donor.getLastDonationDate()).isEqualTo(LocalDate.now());
        assertThrows(InvalidOperationException.class, () -> service.record(new DonationCreateRequest(
            4L, 9L, null, LocalDate.now().plusDays(1), 1, null)));
    }

    @Test
    void createsAndReadsNotificationsAndReports() {
        NotificationService notificationService = new NotificationService(notificationRepository, userRepository);
        ReportService reportService = new ReportService(reportRepository, userRepository, bloodRequestRepository, currentUserService, reportActionRepository);
        User user = new User("User", "user@example.com", null, UserRole.USER);
        Notification notification = new Notification(user, "Update", "A message");
        Report report = new Report(user, null, null, "A report");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(currentUserService.requireCurrentUser()).thenReturn(user);
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
        when(notificationRepository.findByIdAndRecipientId(6L, 5L)).thenReturn(Optional.of(notification));
        when(reportRepository.save(any(Report.class))).thenReturn(report);
        when(reportRepository.findById(7L)).thenReturn(Optional.of(report));

        var createdNotification = notificationService.create(
            new NotificationCreateRequest(5L, "Update", "A message"));
        var readNotification = notificationService.markRead(6L, 5L);
        var createdReport = reportService.create(new ReportCreateRequest(5L, null, "A report"));
        var resolvedReport = reportService.updateStatus(7L, new ReportStatusUpdateRequest(true));

        assertThat(createdNotification.read()).isFalse();
        assertThat(readNotification.read()).isTrue();
        assertThat(createdReport.resolved()).isFalse();
        assertThat(resolvedReport.resolved()).isTrue();
    }
}
