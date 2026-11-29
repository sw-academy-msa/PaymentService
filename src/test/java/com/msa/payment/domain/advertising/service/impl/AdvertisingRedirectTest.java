package com.msa.payment.domain.advertising.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.msa.payment.domain.advertising.entity.AdvertisingPayment;
import com.msa.payment.domain.advertising.exception.AdvertisingException;
import com.msa.payment.domain.advertising.repository.AdvertisingPaymentRepository;
import com.msa.payment.global.config.advertising.AdvertisingProperties;
import com.msa.payment.global.config.toss.TossProperties;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.*;
import java.util.*;

class AdvertisingRedirectTest {
    private static final String ROUTE = "/seller/advertising/toss/";

    @Test
    void acceptsBothFrontendHosts() {
        for (var origin : List.of("https://stockdrop-app.vercel.app", "https://stockdrop.cloud")) {
            var result =
                    checkout(origin + "/#" + ROUTE + "success", origin + "/#" + ROUTE + "fail");
            assertThat(result.successUrl()).isEqualTo(origin + "/#" + ROUTE + "success");
            assertThat(result.failUrl()).isEqualTo(origin + "/#" + ROUTE + "fail");
        }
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
                                        checkout(
                                                result.equals("success")
                                                        ? invalid
                                                        : "https://stockdrop.cloud/#"
                                                                + ROUTE
                                                                + "success",
                                                result.equals("fail")
                                                        ? invalid
                                                        : "https://stockdrop.cloud/#"
                                                                + ROUTE
                                                                + "fail"))
                        .isInstanceOf(AdvertisingException.class);
            }
        }
        assertThatThrownBy(
                        () ->
                                checkout(
                                        "https://stockdrop.cloud/#" + ROUTE + "fail",
                                        "https://stockdrop.cloud/#" + ROUTE + "success"))
                .isInstanceOf(AdvertisingException.class);
    }

    private com.msa.payment.domain.advertising.dto.response.AdvertisingCheckoutResponse checkout(
            String success, String fail) {
        var now = Instant.parse("2030-01-01T00:00:00Z");
        var seller = UUID.randomUUID();
        var payment =
                AdvertisingPayment.prepare(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        seller,
                        200000,
                        "a".repeat(64),
                        now.plusSeconds(300),
                        now);
        var repository = mock(AdvertisingPaymentRepository.class);
        when(repository.findById(payment.id)).thenReturn(Optional.of(payment));
        var policy =
                new AdvertisingProperties(true, true, true, URI.create(success), URI.create(fail));
        var toss =
                new TossProperties(
                        true,
                        "test_synthetic",
                        "test_synthetic",
                        URI.create("https://api.tosspayments.com"),
                        Duration.ofSeconds(3),
                        false);
        return new AdvertisingServiceImpl(
                        repository, policy, toss, Clock.fixed(now, ZoneOffset.UTC))
                .checkout(seller, payment.id);
    }
}
