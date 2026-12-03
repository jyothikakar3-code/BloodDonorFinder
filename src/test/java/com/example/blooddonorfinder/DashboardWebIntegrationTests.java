package com.example.blooddonorfinder;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DashboardWebIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository users;
    @Autowired private DonorRepository donors;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void nonDonorDashboardOffersProfileCreationInsteadOfDonorOnlyLinks() throws Exception {
        User user = saveUser("dashboard-user@example.com");

        mockMvc.perform(get("/dashboard").with(user(user.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Become a donor")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Donation history"))));
    }

    @Test
    void donorDashboardShowsDonorOnlyLinks() throws Exception {
        User user = saveUser("dashboard-donor@example.com");
        donors.save(new Donor(user, BloodGroup.A_POSITIVE, "Bengaluru"));

        mockMvc.perform(get("/dashboard").with(user(user.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Available requests")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Donation history")));
    }

    private User saveUser(String email) {
        return users.save(new User("Dashboard User", email, null,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
