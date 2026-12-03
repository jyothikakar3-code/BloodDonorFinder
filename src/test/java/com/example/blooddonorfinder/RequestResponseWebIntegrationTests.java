package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.ResponseStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.RequestResponseRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RequestResponseWebIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private DonorRepository donorRepository;
    @Autowired private BloodRequestRepository bloodRequestRepository;
    @Autowired private RequestResponseRepository responseRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void donorCanRespondOnceWithoutSeeingRequesterIdentity() throws Exception {
        User requester = saveUser("requester-private@example.com", "Private Requester");
        User donorUser = saveUser("responding-donor@example.com", "Responding Donor");
        donorRepository.save(new Donor(donorUser, BloodGroup.O_NEGATIVE, "Bengaluru"));
        BloodRequest request = bloodRequestRepository.save(new BloodRequest(requester, null, BloodGroup.O_NEGATIVE,
            2, UrgencyLevel.CRITICAL, "Coordination through hospital", LocalDate.now().plusDays(1)));

        mockMvc.perform(get("/donor/requests").with(user(donorUser.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Coordination through hospital")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Private Requester"))))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("requester-private@example.com"))));

        mockMvc.perform(post("/donor/requests/{id}/respond", request.getId())
                .with(user(donorUser.getEmail()).roles("USER")).with(csrf())
                .param("decision", "ACCEPTED").param("message", "I can coordinate."))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/donor/requests"));

        assertThat(responseRepository.findByBloodRequestId(request.getId())).singleElement()
            .extracting(RequestResponse::getStatus).isEqualTo(ResponseStatus.ACCEPTED);

        mockMvc.perform(post("/donor/requests/{id}/respond", request.getId())
                .with(user(donorUser.getEmail()).roles("USER")).with(csrf())
                .param("decision", "ACCEPTED"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/donor/requests"));
        assertThat(responseRepository.findByBloodRequestId(request.getId())).hasSize(1);
    }

    @Test
    void anotherDonorCannotWithdrawOwnersResponse() throws Exception {
        User requester = saveUser("requester@example.com", "Requester");
        User ownerUser = saveUser("response-owner@example.com", "Response Owner");
        User otherUser = saveUser("response-other@example.com", "Response Other");
        Donor owner = donorRepository.save(new Donor(ownerUser, BloodGroup.A_POSITIVE, "Bengaluru"));
        donorRepository.save(new Donor(otherUser, BloodGroup.A_POSITIVE, "Bengaluru"));
        BloodRequest request = bloodRequestRepository.save(new BloodRequest(requester, null, BloodGroup.A_POSITIVE,
            1, UrgencyLevel.HIGH, null, LocalDate.now().plusDays(1)));
        RequestResponse response = responseRepository.save(new RequestResponse(request, owner, "I can help"));

        mockMvc.perform(post("/donor/responses/{id}/withdraw", response.getId())
                .with(user(otherUser.getEmail()).roles("USER")).with(csrf()))
            .andExpect(status().isForbidden());
    }

    @Test
    void userWithoutDonorProfileIsGuidedToProfileCreationBeforeViewingAvailableRequests() throws Exception {
        User user = saveUser("no-request-profile@example.com", "Not A Donor");

        mockMvc.perform(get("/donor/requests").with(user(user.getEmail()).roles("USER")))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/donor/profile/create"));
    }

    private User saveUser(String email, String fullName) {
        return userRepository.save(new User(fullName, email, null,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
