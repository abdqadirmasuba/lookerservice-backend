package com.lookerservice.platform.settings.models;

public enum SettingType {
	TEXT, NUMBER, FLAG;

	public boolean accepts(String value) {
		return switch (this) {
			case TEXT -> true;
			case NUMBER -> value.matches("-?\\d{1,18}");
			case FLAG -> value.equals("true") || value.equals("false");
		};
	}

}
