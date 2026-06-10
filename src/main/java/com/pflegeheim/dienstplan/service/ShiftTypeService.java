package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.ShiftType;
import com.pflegeheim.dienstplan.repository.ShiftTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ShiftTypeService {

    private final ShiftTypeRepository shiftTypeRepository;

    @Transactional(readOnly = true)
    public List<ShiftType> findAll() {
        return shiftTypeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<ShiftType> findActive() {
        return shiftTypeRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<ShiftType> findActiveWorkShifts() {
        return shiftTypeRepository.findByActiveTrueAndCountsAsWorkTrue();
    }

    @Transactional(readOnly = true)
    public ShiftType findById(Long id) {
        return shiftTypeRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Diensttyp nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<ShiftType> findByCode(String code) {
        return shiftTypeRepository.findByCode(code);
    }

    public ShiftType save(ShiftType shiftType) {
        return shiftTypeRepository.save(shiftType);
    }

    public void delete(Long id) {
        shiftTypeRepository.deleteById(id);
    }
}
