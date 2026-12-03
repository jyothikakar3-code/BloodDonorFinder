package com.example.blooddonorfinder;

import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.Donation;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.entity.Notification;
import com.example.blooddonorfinder.entity.User;
import com.example.blooddonorfinder.entity.UserRole;
import com.example.blooddonorfinder.repository.DonationRepository;
import com.example.blooddonorfinder.repository.DonorRepository;
import com.example.blooddonorfinder.repository.NotificationRepository;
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
class NotificationDonationWebIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private DonorRepository donorRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private DonationRepository donationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void userCanReadOwnNotificationButCannotMarkAnotherUsersNotificationRead() throws Exception {
        User owner = saveUser("notification-owner@example.com");
        User other = saveUser("notification-other@example.com");
        Notification own = notificationRepository.save(new Notification(owner, "Own notice", "For the owner"));
        Notification otherNotification = notificationRepository.save(new Notification(other, "Private notice", "For another user"));

        mockMvc.perform(get("/notifications").with(user(owner.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Own notice")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Private notice"))));

        mockMvc.perform(post("/notifications/{id}/read", own.getId())
                .with(user(owner.getEmail()).roles("USER")).with(csrf()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));
        assertThat(notificationRepository.findById(own.getId()).orElseThrow().isRead()).isTrue();

        mockMvc.perform(post("/notifications/{id}/read", otherNotification.getId())
                .with(user(owner.getEmail()).roles("USER")).with(csrf()))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/notifications"));
        assertThat(notificationRepository.findById(otherNotification.getId()).orElseThrow().isRead()).isFalse();
    }

    @Test
    void donationHistoryIsDerivedFromCurrentDonorProfile() throws Exception {
        User owner = saveUser("history-owner@example.com");
        User other = saveUser("history-other@example.com");
        Donor ownerDonor = donorRepository.save(new Donor(owner, BloodGroup.B_NEGATIVE, "Bengaluru"));
        Donor otherDonor = donorRepository.save(new Donor(other, BloodGroup.O_POSITIVE, "Mysuru"));
        donationRepository.save(new Donation(ownerDonor, null, null, LocalDate.now(), 1, "Owner history note"));
        donationRepository.save(new Donation(otherDonor, null, null, LocalDate.now(), 1, "Other history note"));

        mockMvc.perform(get("/donations").with(user(owner.getEmail()).roles("USER")))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Owner history note")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Other history note"))));
    }

    @Test
    void userWithoutDonorProfileIsGuidedToProfileCreationInsteadOfReceivingJsonBadRequest() throws Exception {
        User user = saveUser("no-history-profile@example.com");

        mockMvc.perform(get("/donations").with(user(user.getEmail()).roles("USER")))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/donor/profile/create"));
    }

    private User saveUser(String email) {
        return userRepository.save(new User("Workflow User", email, null,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
