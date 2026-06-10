package com.pflegeheim.dienstplan.service;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.AvailabilityType;
import com.pflegeheim.dienstplan.domain.enums.VacationStatus;
import com.pflegeheim.dienstplan.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final VacationRepository vacationRepository;
    private final SickLeaveRepository sickLeaveRepository;
    private final ShiftPreferenceRepository preferenceRepository;

    @Transactional(readOnly = true)
    public List<Availability> findByEmployee(Employee employee) {
        return availabilityRepository.findByEmployee(employee);
    }

    @Transactional(readOnly = true)
    public List<Vacation> findVacationsByEmployee(Employee employee) {
        return vacationRepository.findByEmployee(employee);
    }

    @Transactional(readOnly = true)
    public List<SickLeave> findSickLeavesByEmployee(Employee employee) {
        return sickLeaveRepository.findByEmployee(employee);
    }

    @Transactional(readOnly = true)
    public List<ShiftPreference> findPreferencesByEmployee(Employee employee) {
        return preferenceRepository.findByEmployee(employee);
    }

    public Availability saveAvailability(Availability availability) {
        return availabilityRepository.save(availability);
    }

    public void setAvailability(Employee employee, LocalDate date, AvailabilityType type, String note) {
        Optional<Availability> existing = availabilityRepository.findByEmployeeAndDate(employee, date);
        Availability avail = existing.orElse(new Availability());
        avail.setEmployee(employee);
        avail.setDate(date);
        avail.setType(type);
        avail.setNote(note);
        availabilityRepository.save(avail);
    }

    public void deleteAvailability(Long id) {
        availabilityRepository.deleteById(id);
    }

    public Vacation saveVacation(Vacation vacation) {
        return vacationRepository.save(vacation);
    }

    public void deleteVacation(Long id) {
        vacationRepository.deleteById(id);
    }

    public SickLeave saveSickLeave(SickLeave sickLeave) {
        return sickLeaveRepository.save(sickLeave);
    }

    public void deleteSickLeave(Long id) {
        sickLeaveRepository.deleteById(id);
    }

    public ShiftPreference savePreference(ShiftPreference preference) {
        return preferenceRepository.save(preference);
    }

    public void deletePreference(Long id) {
        preferenceRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public boolean isOnVacation(Employee employee, LocalDate date) {
        return !vacationRepository.findApprovedOnDate(employee, date).isEmpty();
    }

    @Transactional(readOnly = true)
    public boolean isOnSickLeave(Employee employee, LocalDate date) {
        return !sickLeaveRepository.findOnDate(employee, date).isEmpty();
    }

    @Transactional(readOnly = true)
    public boolean isUnavailable(Employee employee, LocalDate date) {
        return availabilityRepository.findByEmployeeAndDate(employee, date)
            .map(a -> a.getType() == AvailabilityType.UNAVAILABLE)
            .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<Vacation> findApprovedVacationsInRange(LocalDate start, LocalDate end) {
        return vacationRepository.findApprovedInRange(start, end);
    }

    @Transactional(readOnly = true)
    public List<SickLeave> findSickLeavesInRange(LocalDate start, LocalDate end) {
        return sickLeaveRepository.findInRange(start, end);
    }

    @Transactional(readOnly = true)
    public List<ShiftPreference> findPreferencesInRange(LocalDate start, LocalDate end) {
        return preferenceRepository.findByDateBetween(start, end);
    }

    @Transactional(readOnly = true)
    public List<Availability> findAvailabilityInRange(LocalDate start, LocalDate end) {
        return availabilityRepository.findByDateBetween(start, end);
    }

    @Transactional(readOnly = true)
    public Optional<Availability> findAvailabilityForEmployeeAndDate(Employee employee, LocalDate date) {
        return availabilityRepository.findByEmployeeAndDate(employee, date);
    }

    @Transactional(readOnly = true)
    public Vacation findVacationById(Long id) {
        return vacationRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Urlaub nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public SickLeave findSickLeaveById(Long id) {
        return sickLeaveRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Krankmeldung nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public ShiftPreference findPreferenceById(Long id) {
        return preferenceRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Wunsch nicht gefunden: " + id));
    }

    @Transactional(readOnly = true)
    public Availability findAvailabilityById(Long id) {
        return availabilityRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Verfügbarkeit nicht gefunden: " + id));
    }
}
