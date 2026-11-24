package com.example.blooddonorfinder.repository;

import com.example.blooddonorfinder.entity.BloodRequest;
import com.example.blooddonorfinder.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {

    List<BloodRequest> findByStatus(RequestStatus status);

    List<BloodRequest> findByRequesterId(Long requesterId);

    List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(Long hospitalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from BloodRequest request where request.id = :requestId")
    java.util.Optional<BloodRequest> findByIdForUpdate(@Param("requestId") Long requestId);
}
