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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DonorSearchWebIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private DonorRepository donorRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void authenticatedSearchFiltersDonorsAndOmitsContactDetails() throws Exception {
        User searcher = saveUser("searcher@example.com", "Searcher", "9000000010");
        User matchingUser = saveUser("matching@example.com", "Matching Donor", "9000000011");
        User otherUser = saveUser("other@example.com", "Other Donor", "9000000012");
        Donor matching = donorRepository.save(new Donor(matchingUser, BloodGroup.O_NEGATIVE, "Bengaluru"));
        matching.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        donorRepository.save(matching);
        donorRepository.save(new Donor(otherUser, BloodGroup.A_POSITIVE, "Mysuru"));

        mockMvc.perform(get("/donors").with(user(searcher.getEmail()).roles("USER"))
                .param("bloodGroup", "O_NEGATIVE").param("availabilityStatus", "AVAILABLE")
                .param("city", "Bengaluru"))
            .andExpect(status().isOk()).andExpect(view().name("donor/search"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Matching Donor")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("matching@example.com"))))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("9000000011"))));
    }

    @Test
    void anonymousUsersCannotAccessSearch() throws Exception {
        mockMvc.perform(get("/donors")).andExpect(status().is3xxRedirection());
    }

    private User saveUser(String email, String fullName, String phone) {
        return userRepository.save(new User(fullName, email, phone,
            passwordEncoder.encode("secure-password-123"), UserRole.USER));
    }
}
