package com.example.blooddonorfinder;

import com.example.blooddonorfinder.dto.DonorAvailabilityRequest;
import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.UserRepository;
import com.example.blooddonorfinder.service.DonorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTests {

    private static final String PASSWORD = "secure-password-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DonorRepository donorRepository;

    @Autowired
    private DonorService donorService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registrationStoresBcryptHashAndNeverStoresPlaintext() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                .param("fullName", "Registered User")
                .param("email", "registered@example.com")
                .param("phone", "9000000000")
                .param("password", PASSWORD)
                .param("passwordConfirmation", PASSWORD))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login?registered"));

        User user = userRepository.findByEmailIgnoreCase("registered@example.com").orElseThrow();
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(user.getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
    }

    @Test
    void duplicateEmailIsReportedOnRegistrationForm() throws Exception {
        saveUser("duplicate@example.com", UserRole.USER);

        mockMvc.perform(post("/register").with(csrf())
                .param("fullName", "Another User")
                .param("email", "duplicate@example.com")
                .param("password", PASSWORD)
                .param("passwordConfirmation", PASSWORD))
            .andExpect(status().isOk())
            .andExpect(model().attributeHasFieldErrors("registrationRequest", "email"));
    }

    @Test
    void loginAndLogoutUseTheSession() throws Exception {
        saveUser("login@example.com", UserRole.USER);

        MockHttpSession session = (MockHttpSession) mockMvc.perform(formLogin("/login")
                .user("username", "login@example.com")
                .password("password", PASSWORD))
            .andExpect(redirectedUrl("/home"))
            .andReturn().getRequest().getSession(false);

        mockMvc.perform(post("/logout").with(csrf()).session(session))
            .andExpect(redirectedUrl("/home?logout"));
    }

    @Test
    void invalidCredentialsReturnToLoginWithError() throws Exception {
        saveUser("invalid-login@example.com", UserRole.USER);

        mockMvc.perform(formLogin("/login")
                .user("username", "invalid-login@example.com")
                .password("password", "wrong-password"))
            .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void anonymousUsersAreRedirectedAndCsrfIsRequired() throws Exception {
        mockMvc.perform(get("/protected-area"))
            .andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/register")
                .param("fullName", "No Csrf")
                .param("email", "no-csrf@example.com")
                .param("password", PASSWORD)
                .param("passwordConfirmation", PASSWORD))
            .andExpect(status().isForbidden());
    }

    @Test
    void roleRulesBlockUserFromAdminAndStaffRoutes() throws Exception {
        mockMvc.perform(get("/admin/check").with(user("user@example.com").roles("USER")))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/staff/check").with(user("user@example.com").roles("USER")))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/check").with(user("admin@example.com").roles("ADMIN")))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/staff/check").with(user("staff@example.com").roles("HOSPITAL_STAFF")))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "other@example.com", roles = "USER")
    void ownershipCheckPreventsAnotherUserChangingDonorAvailability() {
        User owner = saveUser("owner@example.com", UserRole.USER);
        saveUser("other@example.com", UserRole.USER);
        Donor donor = donorRepository.save(new Donor(owner, BloodGroup.A_POSITIVE, "Bengaluru"));

        assertThrows(AccessDeniedException.class,
            () -> donorService.changeAvailability(donor.getId(),
                new DonorAvailabilityRequest(AvailabilityStatus.PAUSED)));
    }

    private User saveUser(String email, UserRole role) {
        return userRepository.save(new User("Test User", email, null, passwordEncoder.encode(PASSWORD), role));
    }
}
