package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.DonorSearchRequest;
import com.example.blooddonorfinder.dto.DonorSummaryResponse;
import com.example.blooddonorfinder.entity.Donor;
import com.example.blooddonorfinder.repository.DonorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DonorSearchService {

    private final DonorRepository donorRepository;

    public DonorSearchService(DonorRepository donorRepository) {
        this.donorRepository = donorRepository;
    }

    @Transactional(readOnly = true)
    public List<DonorSummaryResponse> search(DonorSearchRequest request) {
        DonorSearchRequest criteria = request == null ? new DonorSearchRequest(null, null, null) : request;
        String city = criteria.city() == null || criteria.city().isBlank() ? null : criteria.city().trim();
        return donorRepository.search(criteria.bloodGroup(), criteria.availabilityStatus(), city)
            .stream()
            .map(this::toSummary)
            .toList();
    }

    private DonorSummaryResponse toSummary(Donor donor) {
        return new DonorSummaryResponse(
            donor.getId(),
            donor.getUser().getFullName(),
            donor.getBloodGroup(),
            donor.getAvailabilityStatus(),
            donor.getCity());
    }
}
