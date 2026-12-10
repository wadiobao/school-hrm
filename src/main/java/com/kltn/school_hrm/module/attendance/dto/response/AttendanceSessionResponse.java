package com.kltn.school_hrm.module.attendance.dto.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AttendanceSessionResponse {
    private Long id;
    private LocalDateTime checkIn;
    private LocalDateTime checkOut;
    private Integer workedMinutes;
    private String scheduleSlotLabel;
    private String scheduleSource; // TIMETABLE, SHIFT, NONE
    private Boolean outsideShift;
}
