package com.lookerservice.platform.settings.internal.web;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.lookerservice.platform.settings.internal.domain.CurrentSetting;
import com.lookerservice.platform.settings.internal.usecase.ChangeSetting;
import com.lookerservice.platform.settings.internal.usecase.ListSettings;

@RestController
class SettingsAdminController {

	private final ListSettings listSettings;
	private final ChangeSetting changeSetting;

	SettingsAdminController(ListSettings listSettings, ChangeSetting changeSetting) {
		this.listSettings = listSettings;
		this.changeSetting = changeSetting;
	}

	@GetMapping("/api/admin/settings")
	@PreAuthorize("hasAuthority('settings.read')")
	List<CurrentSetting> all() {
		return listSettings.execute();
	}

	@PutMapping("/api/admin/settings/{key}")
	@PreAuthorize("hasAuthority('settings.write')")
	CurrentSetting change(@PathVariable String key, @Valid @RequestBody ChangeSettingRequest request) {
		return changeSetting.execute(key, request.value());
	}

}
