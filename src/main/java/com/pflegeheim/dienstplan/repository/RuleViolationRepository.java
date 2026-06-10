package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.RuleViolation;
import com.pflegeheim.dienstplan.domain.Schedule;
import com.pflegeheim.dienstplan.domain.enums.ViolationSeverity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RuleViolationRepository extends JpaRepository<RuleViolation, Long> {
    List<RuleViolation> findByScheduleOrderByViolationDateAsc(Schedule schedule);
    List<RuleViolation> findByScheduleAndSeverity(Schedule schedule, ViolationSeverity severity);
    void deleteBySchedule(Schedule schedule);
}
