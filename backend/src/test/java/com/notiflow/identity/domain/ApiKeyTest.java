package com.notiflow.identity.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyTest {

    @Test
    void generatesUniqueKeysWithAReadablePrefix() {
        ApiKey first = ApiKey.generate();
        ApiKey second = ApiKey.generate();

        assertThat(first.value()).startsWith("nf_").hasSize(46).isNotEqualTo(second.value());
        assertThat(first.prefix()).hasSize(11).isEqualTo(first.value().substring(0, 11));
    }

    @Test
    void hashesWithSha256() {
        assertThat(new ApiKey("abc").hash())
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void neverPrintsItsValue() {
        ApiKey key = ApiKey.generate();

        assertThat(key.toString()).doesNotContain(key.value());
    }
}
