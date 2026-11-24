package com.example.blooddonorfinder.repository;

import com.example.blooddonorfinder.entity.RequestResponse;
import com.example.blooddonorfinder.entity.ResponseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;

public interface RequestResponseRepository extends JpaRepository<RequestResponse, Long> {

    boolean existsByBloodRequestIdAndDonorId(Long bloodRequestId, Long donorId);

    boolean existsByBloodRequestIdAndDonorIdAndStatus(Long bloodRequestId, Long donorId, ResponseStatus status);

    List<RequestResponse> findByBloodRequestId(Long bloodRequestId);

    List<RequestResponse> findByDonorIdAndStatus(Long donorId, ResponseStatus status);

    List<RequestResponse> findByDonorIdOrderByRespondedAtDesc(Long donorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select response from RequestResponse response where response.id = :responseId")
    java.util.Optional<RequestResponse> findByIdForUpdate(@Param("responseId") Long responseId);
}
