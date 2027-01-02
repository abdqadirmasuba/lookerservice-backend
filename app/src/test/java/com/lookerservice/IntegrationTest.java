package com.lookerservice;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.lookerservice.platform.settings.models.Setting;
import com.lookerservice.platform.settings.models.SettingType;

/**
 * A test of the whole app with the test database. Changes are undone after each test. Use this one
 * annotation without additions, so that all tests share one running app.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import({ IntegrationTest.TestSettings.class, TestGoogle.class, TestStorage.class })
public @interface IntegrationTest {

	@TestConfiguration(proxyBeanMethods = false)
	class TestSettings {

		@Bean
		Setting testSetting() {
			return new Setting("test.days", SettingType.NUMBER, "7", "Only for tests");
		}

	}

}
