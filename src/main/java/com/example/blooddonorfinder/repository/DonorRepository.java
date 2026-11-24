package com.example.blooddonorfinder.repository;

import com.example.blooddonorfinder.entity.AvailabilityStatus;
import com.example.blooddonorfinder.entity.BloodGroup;
import com.example.blooddonorfinder.entity.Donor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DonorRepository extends JpaRepository<Donor, Long> {

    Optional<Donor> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    List<Donor> findByBloodGroupAndAvailabilityStatus(BloodGroup bloodGroup,
                                                       AvailabilityStatus availabilityStatus);

    @Query("""
        select d from Donor d
        where (:bloodGroup is null or d.bloodGroup = :bloodGroup)
          and (:availabilityStatus is null or d.availabilityStatus = :availabilityStatus)
          and (:city is null or lower(d.city) = lower(:city))
        order by d.id
        """)
    List<Donor> search(@Param("bloodGroup") BloodGroup bloodGroup,
                       @Param("availabilityStatus") AvailabilityStatus availabilityStatus,
                       @Param("city") String city);
}
