package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class DonorWebIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DonorRepository donorRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void anonymousUserIsRedirectedFromDonorProfile() throws Exception {
        mockMvc.perform(get("/donor/profile"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void authenticatedUserCanCreateOwnDonorProfile() throws Exception {
        User user = saveUser("profile-owner@example.com");

        mockMvc.perform(post("/donor/profile/create").with(user(user.getEmail()).roles("USER")).with(csrf())
                .param("bloodGroup", "O_POSITIVE")
                .param("city", "Bengaluru"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/donor/profile?created"));

        Donor donor = donorRepository.findByUserId(user.getId()).orElseThrow();
        assertThat(donor.getBloodGroup()).isEqualTo(BloodGroup.O_POSITIVE);
        assertThat(donor.getCity()).isEqualTo("Bengaluru");
    }

    @Test
    void authenticatedDonorCanOnlyUpdateTheirOwnAvailability() throws Exception {
        User user = saveUser("available@example.com");
        Donor donor = donorRepository.save(new Donor(user, BloodGroup.A_NEGATIVE, "Mysuru"));

        mockMvc.perform(post("/donor/profile/availability").with(user(user.getEmail()).roles("USER")).with(csrf())
                .param("availabilityStatus", "PAUSED"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/donor/profile?availabilityUpdated"));

        assertThat(donorRepository.findById(donor.getId()).orElseThrow().getAvailabilityStatus())
            .isEqualTo(AvailabilityStatus.PAUSED);
    }

    @Test
    void profileCreateFormDisplaysForAuthenticatedUserWithoutProfile() throws Exception {
        User user = saveUser("new-donor@example.com");

        mockMvc.perform(get("/donor/profile/create").with(user(user.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(view().name("donor/profile-create"));
    }

    private User saveUser(String email) {
        return userRepository.save(new User("Profile User", email, null,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
