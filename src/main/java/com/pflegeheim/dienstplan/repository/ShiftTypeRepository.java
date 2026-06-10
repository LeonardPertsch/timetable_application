package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.ShiftType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShiftTypeRepository extends JpaRepository<ShiftType, Long> {
    List<ShiftType> findByActiveTrue();
    List<ShiftType> findByActiveTrueAndCountsAsWorkTrue();
    Optional<ShiftType> findByCode(String code);
}
