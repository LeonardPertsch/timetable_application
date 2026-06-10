package com.pflegeheim.dienstplan.config;

import com.pflegeheim.dienstplan.domain.*;
import com.pflegeheim.dienstplan.domain.enums.*;
import com.pflegeheim.dienstplan.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftTypeRepository shiftTypeRepository;
    private final VacationRepository vacationRepository;
    private final SickLeaveRepository sickLeaveRepository;
    private final ShiftPreferenceRepository preferenceRepository;
    private final ScheduleRepository scheduleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Daten bereits vorhanden. Initialisierung übersprungen.");
            return;
        }
        log.info("Initialisiere Beispieldaten...");

        // Shift types
        ShiftType frueh = createShiftType("Frühdienst", "FD", "06:00", "14:00", false, "#4CAF50", null, 2);
        ShiftType spaet = createShiftType("Spätdienst", "SD", "14:00", "22:00", false, "#FF9800", null, 2);
        ShiftType nacht = createShiftType("Nachtdienst", "ND", "22:00", "06:00", true, "#3F51B5", null, 1);
        ShiftType zwischen = createShiftType("Zwischendienst", "ZD", "10:00", "18:00", false, "#00BCD4", null, 1);
        ShiftType frei = createShiftType("Frei", "FR", null, null, false, "#9E9E9E", null, 0);
        frei.setCountsAsWork(false);
        shiftTypeRepository.save(frei);
        ShiftType urlaub = createShiftType("Urlaub", "URL", null, null, false, "#8BC34A", null, 0);
        urlaub.setCountsAsWork(false);
        shiftTypeRepository.save(urlaub);
        ShiftType krank = createShiftType("Krankheit", "KR", null, null, false, "#F44336", null, 0);
        krank.setCountsAsWork(false);
        shiftTypeRepository.save(krank);
        ShiftType fortbildung = createShiftType("Fortbildung", "FB", "08:00", "16:00", false, "#9C27B0", null, 0);
        fortbildung.setCountsAsWork(false);
        shiftTypeRepository.save(fortbildung);

        // Station 1 employees
        Employee sl = createEmployee("Maria", "Wagner", "Stationsleitung", "m.wagner@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 1",
            Set.of(QualificationLevel.STATIONSLEITUNG, QualificationLevel.PFLEGEFACHKRAFT));
        Employee e1 = createEmployee("Thomas", "Müller", "Pflegefachkraft", "t.mueller@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 1",
            Set.of(QualificationLevel.PFLEGEFACHKRAFT));
        Employee e2 = createEmployee("Sandra", "Becker", "Pflegefachkraft", "s.becker@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 1",
            Set.of(QualificationLevel.PFLEGEFACHKRAFT));
        Employee e3 = createEmployee("Klaus", "Hoffmann", "Pflegefachkraft", "k.hoffmann@pflege.de",
            EmploymentType.TEILZEIT, 30, 4, 5, "Station 1",
            Set.of(QualificationLevel.PFLEGEFACHKRAFT));
        Employee e4 = createEmployee("Petra", "Koch", "Pflegehelfer", "p.koch@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 1",
            Set.of(QualificationLevel.PFLEGEHELFER));
        Employee e5 = createEmployee("Hans", "Fischer", "Pflegehelfer", "h.fischer@pflege.de",
            EmploymentType.TEILZEIT, 25, 4, 5, "Station 1",
            Set.of(QualificationLevel.PFLEGEHELFER));
        Employee e6 = createEmployee("Anna", "Schäfer", "Auszubildende", "a.schaefer@pflege.de",
            EmploymentType.AUSZUBILDENDER, 40, 5, 5, "Station 1",
            Set.of(QualificationLevel.AUSZUBILDENDER));

        // Station 2 employees
        Employee sl2 = createEmployee("Michael", "Braun", "Stationsleitung", "m.braun@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 2",
            Set.of(QualificationLevel.STATIONSLEITUNG, QualificationLevel.PFLEGEFACHKRAFT));
        Employee e7 = createEmployee("Julia", "Weber", "Pflegefachkraft", "j.weber@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 2",
            Set.of(QualificationLevel.PFLEGEFACHKRAFT));
        Employee e8 = createEmployee("Stefan", "Richter", "Pflegefachkraft", "s.richter@pflege.de",
            EmploymentType.VOLLZEIT, 40, 5, 5, "Station 2",
            Set.of(QualificationLevel.PFLEGEFACHKRAFT));
        Employee e9 = createEmployee("Lisa", "Klein", "Pflegehelfer", "l.klein@pflege.de",
            EmploymentType.TEILZEIT, 30, 4, 5, "Station 2",
            Set.of(QualificationLevel.PFLEGEHELFER));
        Employee e10 = createEmployee("Martin", "Wolf", "Pflegehelfer", "m.wolf@pflege.de",
            EmploymentType.MINIJOB, 15, 3, 4, "Station 2",
            Set.of(QualificationLevel.PFLEGEHELFER));
        Employee e11 = createEmployee("Nina", "Neumann", "Auszubildende", "n.neumann@pflege.de",
            EmploymentType.AUSZUBILDENDER, 40, 5, 5, "Station 2",
            Set.of(QualificationLevel.AUSZUBILDENDER));

        // Users
        AppUser admin = new AppUser("admin", passwordEncoder.encode("admin123"), UserRole.ADMIN);
        userRepository.save(admin);

        AppUser planner = new AppUser("planer", passwordEncoder.encode("planer123"), UserRole.PLANNER);
        planner.setEmployee(sl);
        userRepository.save(planner);

        AppUser empUser = new AppUser("mueller", passwordEncoder.encode("mueller123"), UserRole.EMPLOYEE);
        empUser.setEmployee(e1);
        userRepository.save(empUser);

        // Vacations (next month)
        LocalDate nextMonth = LocalDate.now().plusMonths(1).withDayOfMonth(1);
        createVacation(e3, nextMonth.plusDays(7), nextMonth.plusDays(14));
        createVacation(e7, nextMonth.plusDays(2), nextMonth.plusDays(9));

        // Sick leave
        LocalDate today = LocalDate.now();
        if (today.getDayOfMonth() <= 25) {
            createSickLeave(e5, today.minusDays(2), today.plusDays(3));
        }

        // Preferences
        createPreference(e1, nextMonth, null, PreferenceType.AVOID, "Urlaub Wochenende");
        createPreference(e2, nextMonth.plusDays(1), frueh, PreferenceType.PREFER, null);
        createPreference(e4, nextMonth.plusDays(5), null, PreferenceType.AVOID, "Familienfeier");

        log.info("Beispieldaten erfolgreich angelegt.");
    }

    private ShiftType createShiftType(String name, String code, String startStr, String endStr,
            boolean night, String color, QualificationLevel qual, int required) {
        ShiftType st = new ShiftType();
        st.setName(name);
        st.setCode(code);
        if (startStr != null) st.setStartTime(LocalTime.parse(startStr));
        if (endStr != null) st.setEndTime(LocalTime.parse(endStr));
        st.setNightShift(night);
        st.setCountsAsWork(true);
        st.setColor(color);
        st.setRequiredQualification(qual);
        st.setDefaultRequiredStaff(required);
        st.setActive(true);
        return shiftTypeRepository.save(st);
    }

    private Employee createEmployee(String first, String last, String station, String email,
            EmploymentType empType, int hours, int maxShifts, int maxConsec, String stationName,
            Set<QualificationLevel> quals) {
        Employee e = new Employee();
        e.setFirstName(first);
        e.setLastName(last);
        e.setEmail(email);
        e.setEmploymentType(empType);
        e.setWeeklyHours(hours);
        e.setMaxShiftsPerWeek(maxShifts);
        e.setMaxConsecutiveWorkDays(maxConsec);
        e.setStation(stationName);
        e.setQualifications(quals);
        e.setActive(true);
        return employeeRepository.save(e);
    }

    private void createVacation(Employee emp, LocalDate start, LocalDate end) {
        Vacation v = new Vacation();
        v.setEmployee(emp);
        v.setStartDate(start);
        v.setEndDate(end);
        v.setStatus(VacationStatus.APPROVED);
        vacationRepository.save(v);
    }

    private void createSickLeave(Employee emp, LocalDate start, LocalDate end) {
        SickLeave sl = new SickLeave();
        sl.setEmployee(emp);
        sl.setStartDate(start);
        sl.setEndDate(end);
        sickLeaveRepository.save(sl);
    }

    private void createPreference(Employee emp, LocalDate date, ShiftType shiftType,
            PreferenceType type, String note) {
        ShiftPreference pref = new ShiftPreference();
        pref.setEmployee(emp);
        pref.setDate(date);
        pref.setShiftType(shiftType);
        pref.setPreferenceType(type);
        pref.setNote(note);
        preferenceRepository.save(pref);
    }
}
