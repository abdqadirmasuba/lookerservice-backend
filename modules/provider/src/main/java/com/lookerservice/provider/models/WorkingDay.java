package com.lookerservice.provider.models;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * A day they work, in Ugandan time. By appointment, both times are null. Closing at or before the opening time means
 * the next day, so 00:00 to 00:00 is the whole day.
 */
public record WorkingDay(DayOfWeek day, @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
		@JsonFormat(pattern = "HH:mm") LocalTime closesAt, boolean byAppointment) {
}
