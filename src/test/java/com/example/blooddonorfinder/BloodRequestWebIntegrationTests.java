package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.RequestStatus;
import com.example.blooddonorfinder.entity.UrgencyLevel;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.BloodRequestRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BloodRequestWebIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private BloodRequestRepository bloodRequestRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void authenticatedUserCanCreateAndCancelOwnRequest() throws Exception {
        User owner = saveUser("request-owner@example.com");

        mockMvc.perform(post("/requests/create").with(user(owner.getEmail()).roles("USER")).with(csrf())
                .param("bloodGroup", "B_POSITIVE").param("unitsRequired", "2")
                .param("urgency", "HIGH").param("neededBy", LocalDate.now().plusDays(1).toString())
                .param("description", "Hospital coordination needed."))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/requests?created"));

        BloodRequest request = bloodRequestRepository.findByRequesterId(owner.getId()).getFirst();
        mockMvc.perform(post("/requests/{id}/cancel", request.getId())
                .with(user(owner.getEmail()).roles("USER")).with(csrf()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/requests?cancelled"));
        assertThat(bloodRequestRepository.findById(request.getId()).orElseThrow().getStatus())
            .isEqualTo(RequestStatus.CANCELLED);
    }

    @Test
    void userCannotEditAnotherUsersRequest() throws Exception {
        User owner = saveUser("owner-request@example.com");
        User other = saveUser("other-request@example.com");
        BloodRequest request = bloodRequestRepository.save(new BloodRequest(owner, null, BloodGroup.A_POSITIVE,
            1, UrgencyLevel.MEDIUM, "Private request", LocalDate.now().plusDays(1)));

        mockMvc.perform(get("/requests/{id}/edit", request.getId()).with(user(other.getEmail()).roles("USER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidRequestFormIsRenderedWithErrors() throws Exception {
        User owner = saveUser("invalid-request@example.com");

        mockMvc.perform(post("/requests/create").with(user(owner.getEmail()).roles("USER")).with(csrf())
                .param("bloodGroup", "").param("unitsRequired", "0").param("urgency", ""))
            .andExpect(status().isOk()).andExpect(view().name("request/create"));
    }

    private User saveUser(String email) {
        return userRepository.save(new User("Request User", email, null,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
