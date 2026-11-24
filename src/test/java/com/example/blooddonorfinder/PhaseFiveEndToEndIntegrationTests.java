package com.example.blooddonorfinder;

import com.example.blooddonorfinder.dto.AdminBootstrapRequest;
import com.example.blooddonorfinder.dto.DonationCreateRequest;
import com.example.blooddonorfinder.dto.ReportCreateRequest;
import com.example.blooddonorfinder.dto.ReportModerationRequest;
import com.example.blooddonorfinder.dto.RequestStatusChangeRequest;
import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donation;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.entity.ReportModerationActionType;
import com.example.blooddonorfinder.entity.ReportModerationStatus;
import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.exception.InvalidOperationException;
import com.example.blooddonorfinder.repository.AdminBootstrapStateRepository;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonationRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.HospitalRepository;
import com.example.blooddonorfinder.repository.ReportModerationActionRepository;
import com.example.blooddonorfinder.repository.ReportRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import com.example.blooddonorfinder.service.AdminBootstrapService;
import com.example.blooddonorfinder.service.DonationService;
import com.example.blooddonorfinder.service.HospitalOperationsService;
import com.example.blooddonorfinder.service.ReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@SpringBootTest(properties = "app.admin-bootstrap-token=phase6-bootstrap-token")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PhaseFiveEndToEndIntegrationTests {

    @Autowired private AdminBootstrapService bootstrapService;
    @Autowired private HospitalOperationsService hospitalOperations;
    @Autowired private DonationService donations;
    @Autowired private ReportService reports;
    @Autowired private UserRepository users;
    @Autowired private HospitalRepository hospitals;
    @Autowired private DonorRepository donors;
    @Autowired private BloodRequestRepository requests;
    @Autowired private RequestResponseRepository responses;
    @Autowired private DonationRepository donationRepository;
    @Autowired private ReportRepository reportRepository;
    @Autowired private ReportModerationActionRepository moderationActions;
    @Autowired private AdminBootstrapStateRepository bootstrapStates;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "web-admin@example.test", roles = "ADMIN")
    void adminCanProvisionHospitalAndStaffThroughCsrfProtectedMvcForms() throws Exception {
        saveUser("web-admin@example.test", UserRole.ADMIN);
        mockMvc.perform(post("/admin/hospitals").with(SecurityMockMvcRequestPostProcessors.csrf())
                .param("name", "MVC Hospital").param("address", "1 Web St")
                .param("city", "Mumbai").param("phone", "9000000000").param("email", "mvc-hospital@example.test"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/hospitals?created"));
        Hospital hospital = hospitals.findAll().stream().filter(value -> value.getName().equals("MVC Hospital")).findFirst().orElseThrow();
        mockMvc.perform(post("/admin/staff").with(SecurityMockMvcRequestPostProcessors.csrf())
                .param("fullName", "MVC Staff").param("email", "mvc-staff@example.test")
                .param("phone", "9000000001").param("password", "mvc-staff-password-123")
                .param("passwordConfirmation", "mvc-staff-password-123").param("hospitalId", hospital.getId().toString()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/users?staffCreated"));
        User staff = users.findByEmailIgnoreCase("mvc-staff@example.test").orElseThrow();
        assertThat(staff.getRole()).isEqualTo(UserRole.HOSPITAL_STAFF);
        assertThat(staff.getHospital().getId()).isEqualTo(hospital.getId());
        mockMvc.perform(post("/admin/hospitals").param("name", "No CSRF").param("address", "No CSRF"))
            .andExpect(status().isForbidden());
    }

    @Test
    void bootstrapCreatesExactlyOneAdminAndPersistsItsCompletionAudit() {
        bootstrapService.bootstrap(new AdminBootstrapRequest("Bootstrap Admin", "bootstrap@example.test", null,
            "bootstrap-password-123", "bootstrap-password-123", "phase6-bootstrap-token"));

        User administrator = users.findByEmailIgnoreCase("bootstrap@example.test").orElseThrow();
        assertThat(administrator.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(passwordEncoder.matches("bootstrap-password-123", administrator.getPasswordHash())).isTrue();
        assertThat(bootstrapStates.findById((byte) 1).orElseThrow().isBootstrapCompleted()).isTrue();
        assertThrows(InvalidOperationException.class, () -> bootstrapService.bootstrap(new AdminBootstrapRequest(
            "Second Admin", "second@example.test", null, "another-password-123", "another-password-123", "phase6-bootstrap-token")));
        assertThat(users.existsByEmailIgnoreCase("second@example.test")).isFalse();
    }

    @Test
    @WithMockUser(username = "staff-one@example.test", roles = "HOSPITAL_STAFF")
    void hospitalStaffCanOnlyReadAndChangeRequestsForTheirAssignedHospital() {
        Hospital ownHospital = hospitals.saveAndFlush(new Hospital("Own Hospital", "1 Own St", "Pune", null, null));
        Hospital otherHospital = hospitals.saveAndFlush(new Hospital("Other Hospital", "2 Other St", "Pune", null, null));
        User staff = saveUser("staff-one@example.test", UserRole.HOSPITAL_STAFF);
        staff.setHospital(ownHospital);
        users.saveAndFlush(staff);
        BloodRequest ownRequest = requests.saveAndFlush(requestFor(ownHospital));
        BloodRequest otherRequest = requests.saveAndFlush(requestFor(otherHospital));

        assertThat(hospitalOperations.requestsForCurrentStaffHospital()).extracting("id")
            .containsExactly(ownRequest.getId());
        hospitalOperations.changeStatus(ownRequest.getId(), new RequestStatusChangeRequest(RequestStatus.PARTIALLY_FULFILLED));
        assertThat(requests.findById(ownRequest.getId()).orElseThrow().getStatus()).isEqualTo(RequestStatus.PARTIALLY_FULFILLED);
        assertThrows(InvalidOperationException.class, () -> hospitalOperations.changeStatus(otherRequest.getId(),
            new RequestStatusChangeRequest(RequestStatus.FULFILLED)));
    }

    @Test
    @WithMockUser(username = "donation-staff@example.test", roles = "HOSPITAL_STAFF")
    void verifiedDonationRequiresAcceptedResponseAndPreservesRecorderAudit() {
        Hospital hospital = hospitals.saveAndFlush(new Hospital("Donation Hospital", "1 Donation St", "Chennai", null, null));
        User staff = saveUser("donation-staff@example.test", UserRole.HOSPITAL_STAFF);
        staff.setHospital(hospital);
        users.saveAndFlush(staff);
        Donor donor = donorFor("accepted-donor@example.test");
        BloodRequest request = requests.saveAndFlush(requestFor(hospital));
        RequestResponse accepted = responses.saveAndFlush(new RequestResponse(request, donor, "Available"));
        accepted.setStatus(ResponseStatus.ACCEPTED);
        responses.saveAndFlush(accepted);

        donations.record(new DonationCreateRequest(donor.getId(), request.getId(), null, LocalDate.now(), 1, "Verified"));
        Donation donation = donationRepository.findByDonorIdOrderByDonationDateDesc(donor.getId()).getFirst();
        assertThat(donation.getRecordedBy().getId()).isEqualTo(staff.getId());
        assertThat(donation.getRecordedAt()).isNotNull();
        assertThat(donor.getLastDonationDate()).isEqualTo(LocalDate.now());
        assertThrows(InvalidOperationException.class, () -> donations.record(
            new DonationCreateRequest(donor.getId(), request.getId(), null, LocalDate.now(), 1, "Duplicate")));
    }

    @Test
    @WithMockUser(username = "reporter@example.test", roles = "USER")
    void moderationSuspendsReportedAccountAndKeepsCompleteActionHistory() {
        User reporter = saveUser("reporter@example.test", UserRole.USER);
        User target = saveUser("reported@example.test", UserRole.USER);
        User admin = saveUser("moderator@example.test", UserRole.ADMIN);
        Long reportId = reports.create(new ReportCreateRequest(target.getId(), null, "Unsafe behaviour")).id();

        authenticate(admin);
        reports.moderate(reportId, new ReportModerationRequest(ReportModerationStatus.RESOLVED,
            "Evidence reviewed", true));

        User suspended = users.findById(target.getId()).orElseThrow();
        assertThat(suspended.isActive()).isFalse();
        assertThat(suspended.getStatusChangedBy().getId()).isEqualTo(admin.getId());
        assertThat(suspended.getStatusChangedAt()).isNotNull();
        assertThat(reportRepository.findById(reportId).orElseThrow().getModerationStatus()).isEqualTo(ReportModerationStatus.RESOLVED);
        assertThat(moderationActions.findByReportIdOrderByCreatedAtAsc(reportId)).extracting("action")
            .containsExactly(ReportModerationActionType.RESOLVED, ReportModerationActionType.SUSPENDED_REPORTED_USER);
    }

    @Test
    @WithMockUser(username = "ordinary@example.test", roles = "USER")
    void ordinaryUserCannotRunAdminOrHospitalOperations() {
        saveUser("ordinary@example.test", UserRole.USER);
        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> reports.listAll());
        assertThrows(org.springframework.security.access.AccessDeniedException.class, () -> hospitalOperations.requestsForCurrentStaffHospital());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED, isolation = Isolation.READ_COMMITTED)
    void concurrentDonationVerificationProducesOnlyOnePersistedDonation() throws Exception {
        Hospital hospital = hospitals.saveAndFlush(new Hospital("Concurrent Hospital", "1 Lock St", "Kochi", null, null));
        User staff = saveUser("concurrent-staff@example.test", UserRole.HOSPITAL_STAFF);
        staff.setHospital(hospital);
        users.saveAndFlush(staff);
        Donor donor = donorFor("concurrent-donor@example.test");
        BloodRequest request = requests.saveAndFlush(requestFor(hospital));
        RequestResponse accepted = responses.saveAndFlush(new RequestResponse(request, donor, "Available"));
        accepted.setStatus(ResponseStatus.ACCEPTED);
        responses.saveAndFlush(accepted);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> record = () -> {
                authenticate(staff);
                try {
                    donations.record(new DonationCreateRequest(donor.getId(), request.getId(), null, LocalDate.now(), 1, "Concurrent"));
                    return true;
                } catch (InvalidOperationException exception) {
                    return false;
                } finally {
                    SecurityContextHolder.clearContext();
                }
            };
            List<Future<Boolean>> results = executor.invokeAll(List.of(record, record));
            assertThat(results.stream().filter(result -> {
                try { return result.get(); } catch (Exception exception) { return false; }
            })).hasSize(1);
            assertThat(donationRepository.findByDonorIdOrderByDonationDateDesc(donor.getId())).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private User saveUser(String email, UserRole role) {
        return users.saveAndFlush(new User("Test " + role, email, null, passwordEncoder.encode("test-password-123"), role));
    }

    private Donor donorFor(String email) {
        User user = saveUser(email, UserRole.USER);
        return donors.saveAndFlush(new Donor(user, BloodGroup.O_POSITIVE, "Pune"));
    }

    private BloodRequest requestFor(Hospital hospital) {
        User requester = saveUser("requester-" + System.nanoTime() + "@example.test", UserRole.USER);
        return new BloodRequest(requester, hospital, BloodGroup.O_POSITIVE, 1, UrgencyLevel.HIGH, "Urgent need", LocalDate.now().plusDays(1));
    }

    private void authenticate(User user) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(user.getEmail(), "N/A",
            AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name())));
        SecurityContextHolder.setContext(context);
    }
}
