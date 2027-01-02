package com.lookerservice.provider.internal.usecase.profile;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.membership.models.ProfileRef;
import com.lookerservice.platform.errors.ApiException;
import com.lookerservice.provider.internal.domain.EditRules;
import com.lookerservice.provider.internal.domain.ProviderOverview;
import com.lookerservice.provider.internal.persistence.WorkingHoursRepository;
import com.lookerservice.provider.internal.usecase.access.CheckManager;
import com.lookerservice.provider.internal.usecase.access.LockProvider;
import com.lookerservice.provider.internal.usecase.listing.AnnounceChanges;
import com.lookerservice.provider.internal.usecase.view.ShowProvider;
import com.lookerservice.provider.models.WorkingDay;

/** Replaces all days. A day that is left out is a day off. */
@Component
public class SaveHours {

	private final CheckManager checkManager;
	private final LockProvider lockProvider;
	private final WorkingHoursRepository hours;
	private final AnnounceChanges announceChanges;
	private final ShowProvider showProvider;

	public SaveHours(CheckManager checkManager, LockProvider lockProvider, WorkingHoursRepository hours,
			AnnounceChanges announceChanges, ShowProvider showProvider) {
		this.checkManager = checkManager;
		this.lockProvider = lockProvider;
		this.hours = hours;
		this.announceChanges = announceChanges;
		this.showProvider = showProvider;
	}

	@Transactional
	public ProviderOverview execute(UUID providerId, List<WorkingDay> days) {
		checkManager.execute(ProfileRef.provider(providerId));
		EditRules.checkEditable(lockProvider.execute(providerId).status());
		if (days.stream().map(WorkingDay::day).distinct().count() != days.size()) {
			throw ApiException.invalid("day_twice", "Each day can be in the list once.");
		}
		if (!days.stream().allMatch(day -> (day.opensAt() == null) == day.byAppointment()
				&& (day.closesAt() == null) == day.byAppointment())) {
			throw ApiException.invalid("hours_invalid", "Give each day an opening and a closing time, or \"by appointment\".");
		}
		announceChanges.execute(List.of(providerId), () -> hours.save(providerId, days));
		return showProvider.execute(providerId);
	}

}
