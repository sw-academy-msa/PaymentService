package com.msa.payment.global.config.membership;

import static org.assertj.core.api.Assertions.*;

import com.msa.payment.global.config.advertising.AdvertisingProperties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

class FrontendUrlPropertiesTest {
    @Test
    void keepsExistingDefaultsAndBindsEnvironmentOverrides() throws Exception {
        var environment = new MockEnvironment();
        var sources =
                new YamlPropertySourceLoader()
                        .load("application", new ClassPathResource("application.yaml"));
        sources.forEach(source -> environment.getPropertySources().addLast(source));
        assertUrls(environment, "https://stockdrop-app.vercel.app");
        for (var result : new String[] {"success", "fail"}) {
            environment.setProperty(
                    "PAYMENT_ADVERTISING_" + result.toUpperCase() + "_URL",
                    "https://stockdrop.cloud/#/seller/advertising/toss/" + result);
            environment.setProperty(
                    "MEMBERSHIP_" + result.toUpperCase() + "_URL",
                    "https://stockdrop.cloud/#/membership/billing/" + result);
        }
        assertUrls(environment, "https://stockdrop.cloud");
    }

    @Test
    void keepsMembershipRecordDefaults() {
        var environment = new MockEnvironment().withProperty("membership.amount", "4900");
        var properties =
                Binder.get(environment)
                        .bind("membership", Bindable.of(MembershipProperties.class))
                        .get();
        assertThat(properties.successUrl().toString())
                .isEqualTo("https://stockdrop-app.vercel.app/#/membership/billing/success");
        assertThat(properties.failUrl().toString())
                .isEqualTo("https://stockdrop-app.vercel.app/#/membership/billing/fail");
    }

    private void assertUrls(MockEnvironment environment, String origin) {
        ConfigurationPropertySources.attach(environment);
        var binder = Binder.get(environment);
        var advertising =
                binder.bind("payment.advertising", Bindable.of(AdvertisingProperties.class)).get();
        var membership = binder.bind("membership", Bindable.of(MembershipProperties.class)).get();
        assertThat(advertising.successUrl().toString())
                .isEqualTo(origin + "/#/seller/advertising/toss/success");
        assertThat(advertising.failUrl().toString())
                .isEqualTo(origin + "/#/seller/advertising/toss/fail");
        assertThat(membership.successUrl().toString())
                .isEqualTo(origin + "/#/membership/billing/success");
        assertThat(membership.failUrl().toString())
                .isEqualTo(origin + "/#/membership/billing/fail");
    }
}
