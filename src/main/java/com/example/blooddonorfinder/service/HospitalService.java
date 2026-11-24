package com.example.blooddonorfinder.service;

import com.example.blooddonorfinder.dto.HospitalCreateRequest;
import com.example.blooddonorfinder.entity.Hospital;
import com.example.blooddonorfinder.repository.HospitalRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class HospitalService {
    private final HospitalRepository hospitals;
    public HospitalService(HospitalRepository hospitals) { this.hospitals = hospitals; }
    @Transactional @PreAuthorize("hasRole('ADMIN')")
    public Hospital create(HospitalCreateRequest request) { return hospitals.save(new Hospital(request.name().trim(), request.address().trim(), trim(request.city()), trim(request.phone()), trim(request.email()))); }
    @Transactional(readOnly = true) @PreAuthorize("hasRole('ADMIN')")
    public List<Hospital> list() { return hospitals.findAll(); }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
