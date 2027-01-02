package com.lookerservice.provider.internal.web;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

import com.fasterxml.jackson.annotation.JsonFormat;

import com.lookerservice.provider.models.WorkingDay;

/** @param byAppointment can be left out, which means no */
record DayRequest(@NotNull DayOfWeek day, @JsonFormat(pattern = "HH:mm") LocalTime opensAt,
		@JsonFormat(pattern = "HH:mm") LocalTime closesAt, Boolean byAppointment) {

	WorkingDay toDay() {
		return new WorkingDay(day, opensAt, closesAt, Boolean.TRUE.equals(byAppointment));
	}

}
