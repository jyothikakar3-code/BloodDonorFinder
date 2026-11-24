package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.Donation;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.Notification;
import com.example.blooddonorfinder.entity.Report;
import com.example.blooddonorfinder.entity.ReportModerationAction;
import com.example.blooddonorfinder.entity.ReportModerationActionType;
import com.example.blooddonorfinder.entity.ReportModerationStatus;
import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.DonationRepository;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.NotificationRepository;
import com.example.blooddonorfinder.repository.ReportRepository;
import com.example.blooddonorfinder.repository.ReportModerationActionRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles("test")
class DomainPersistenceTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DonorRepository donorRepository;

    @Autowired
    private DonationRepository donationRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private BloodRequestRepository bloodRequestRepository;

    @Autowired
    private RequestResponseRepository requestResponseRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ReportModerationActionRepository reportModerationActionRepository;

    @Autowired
    private Flyway flyway;

    @Test
    void flywayMigrationRunsAndHibernateValidatesItsSchema() {
        assertThat(flyway.info().current()).isNotNull();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("3");
        assertThat(flyway.info().current().getDescription())
            .isEqualTo("operational audit and moderation");
    }

    @Test
    void persistsEntitiesWithRelationshipsAndStringEnums() {
        User requester = userRepository.saveAndFlush(
            new User("Requester One", "requester@example.com", "9000000001", UserRole.USER));
        User donorUser = userRepository.saveAndFlush(
            new User("Donor One", "donor@example.com", "9000000002", UserRole.USER));
        Donor donor = donorRepository.saveAndFlush(
            new Donor(donorUser, BloodGroup.O_NEGATIVE, "Bengaluru"));
        Hospital hospital = hospitalRepository.saveAndFlush(
            new Hospital("City Hospital", "1 Main Road", "Bengaluru", "9000000003", "hospital@example.com"));
        BloodRequest request = bloodRequestRepository.saveAndFlush(new BloodRequest(
            requester,
            hospital,
            BloodGroup.O_NEGATIVE,
            2,
            UrgencyLevel.HIGH,
            "Urgent blood requirement",
            LocalDate.now().plusDays(1)));

        RequestResponse response = requestResponseRepository.saveAndFlush(
            new RequestResponse(request, donor, "I can donate tomorrow."));
        response.setStatus(ResponseStatus.ACCEPTED);
        requestResponseRepository.saveAndFlush(response);

        assertThat(donorRepository.findByUserId(donorUser.getId())).contains(donor);
        assertThat(donorRepository.findByBloodGroupAndAvailabilityStatus(
            BloodGroup.O_NEGATIVE, donor.getAvailabilityStatus())).contains(donor);
        assertThat(bloodRequestRepository.findByRequesterId(requester.getId())).contains(request);
        assertThat(requestResponseRepository.findByBloodRequestId(request.getId())).contains(response);
        assertEquals(BloodGroup.O_NEGATIVE, donorRepository.findById(donor.getId()).orElseThrow().getBloodGroup());
        assertEquals(ResponseStatus.ACCEPTED,
            requestResponseRepository.findById(response.getId()).orElseThrow().getStatus());

        Donation donation = donationRepository.saveAndFlush(new Donation(
            donor, request, hospital, LocalDate.now(), 1, "Completed donation", requester));
        Notification notification = notificationRepository.saveAndFlush(new Notification(
            donorUser, "Request update", "Your response was accepted."));
        Report report = reportRepository.saveAndFlush(new Report(
            requester, donorUser, request, "Test report"));
        report.moderate(ReportModerationStatus.RESOLVED, requester, "Reviewed and resolved.");
        reportRepository.saveAndFlush(report);
        ReportModerationAction action = reportModerationActionRepository.saveAndFlush(
            new ReportModerationAction(report, requester, ReportModerationActionType.RESOLVED,
                "Reviewed and resolved."));

        assertThat(donationRepository.findById(donation.getId())).contains(donation);
        assertThat(notificationRepository.findByRecipientIdAndReadFalseOrderByCreatedAtDesc(
            donorUser.getId())).contains(notification);
        assertThat(reportRepository.findByResolvedFalseOrderByCreatedAtAsc()).doesNotContain(report);
        assertThat(donation.getRecordedAt()).isNotNull();
        assertThat(donation.getRecordedBy()).isEqualTo(requester);
        assertThat(report.getModerationStatus()).isEqualTo(ReportModerationStatus.RESOLVED);
        assertThat(reportModerationActionRepository.findByReportIdOrderByCreatedAtAsc(report.getId()))
            .contains(action);
    }

    @Test
    void rejectsDuplicateUserEmail() {
        userRepository.saveAndFlush(
            new User("First User", "unique@example.com", null, UserRole.USER));

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(
            new User("Second User", "unique@example.com", null, UserRole.USER)));
    }
}
