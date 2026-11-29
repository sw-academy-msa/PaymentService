package com.msa.payment.global.config.membership;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.net.URI;
import java.util.List;

class MembershipConfigTest {
    private static final String ROUTE = "/membership/billing/";

    @Test
    void acceptsBothFrontendHosts() {
        for (var origin : List.of("https://stockdrop-app.vercel.app", "https://stockdrop.cloud"))
            assertThatCode(
                            () ->
                                    config(
                                            origin + "/#" + ROUTE + "success",
                                            origin + "/#" + ROUTE + "fail",
                                            "prod"))
                    .doesNotThrowAnyException();
    }

    @Test
    void rejectsUntrustedOriginsAndChangedUrlComponents() {
        for (var result : List.of("success", "fail")) {
            for (var prefix :
                    List.of(
                            "https://www.stockdrop.cloud/", "https://stockdrop.cloud.evil.com/",
                            "http://stockdrop.cloud/", "https://stockdrop.cloud:443/",
                            "https://user@stockdrop.cloud/", "https://stockdrop.cloud/other",
                            "https://stockdrop.cloud/?query=value", "https://stockdrop.cloud")) {
                var invalid = prefix + "#" + ROUTE + result;
                assertThatThrownBy(
                                () ->
                                        config(
                                                result.equals("success")
                                                        ? invalid
                                                        : "https://stockdrop.cloud/#"
                                                                + ROUTE
                                                                + "success",
                                                result.equals("fail")
                                                        ? invalid
                                                        : "https://stockdrop.cloud/#"
                                                                + ROUTE
                                                                + "fail",
                                                "prod"))
                        .isInstanceOf(IllegalStateException.class);
            }
        }
        assertThatThrownBy(
                        () ->
                                config(
                                        "https://stockdrop.cloud/#" + ROUTE + "fail",
                                        "https://stockdrop.cloud/#" + ROUTE + "success",
                                        "prod"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsMixedHosts() {
        assertThatThrownBy(
                        () ->
                                config(
                                        "https://stockdrop.cloud/#" + ROUTE + "success",
                                        "https://stockdrop-app.vercel.app/#" + ROUTE + "fail",
                                        "prod"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowsLocalExceptionOnlyWithoutProd() {
        var success = "http://localhost:5179/#" + ROUTE + "success";
        var fail = "http://localhost:5179/#" + ROUTE + "fail";
        assertThatCode(() -> config(success, fail, "local")).doesNotThrowAnyException();
        assertThatThrownBy(() -> config(success, fail, "prod"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> config(success, fail, "local", "prod"))
                .isInstanceOf(IllegalStateException.class);
    }

    private void config(String success, String fail, String... profiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        new MembershipConfig(
                new MembershipProperties(
                        false,
                        false,
                        false,
                        false,
                        4900,
                        "monthly-v1",
                        "recurring-v1",
                        URI.create(success),
                        URI.create(fail),
                        "v1"),
                environment);
    }
}
