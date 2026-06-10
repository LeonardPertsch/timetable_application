package com.pflegeheim.dienstplan.repository;

import com.pflegeheim.dienstplan.domain.Schedule;
import com.pflegeheim.dienstplan.domain.enums.ScheduleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findAllByOrderByStartDateDesc();
    List<Schedule> findByStatus(ScheduleStatus status);
    List<Schedule> findByStationOrderByStartDateDesc(String station);
}
