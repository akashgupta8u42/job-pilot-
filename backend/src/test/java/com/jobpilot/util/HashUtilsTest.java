package com.jobpilot.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HashUtilsTest {

    @Test
    @DisplayName("Should generate deterministic 64-character hex SHA-256 hash")
    void shouldGenerateDeterministicSha256() {
        String input = "Alex Rivera - Java & Spring Boot Developer";
        String hash1 = HashUtils.sha256Hex(input);
        String hash2 = HashUtils.sha256Hex(input);

        assertThat(hash1).isNotEmpty();
        assertThat(hash1).hasSize(64);
        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).matches("^[a-f0-9]{64}$");
    }

    @Test
    @DisplayName("Should produce distinct hashes for different inputs")
    void shouldProduceDistinctHashes() {
        String hash1 = HashUtils.sha256Hex("Resume content A");
        String hash2 = HashUtils.sha256Hex("Resume content B");

        assertThat(hash1).isNotEqualTo(hash2);
    }

    @Test
    @DisplayName("Should handle null and empty string safely")
    void shouldHandleNullAndEmpty() {
        assertThat(HashUtils.sha256Hex(null)).isEmpty();
        assertThat(HashUtils.sha256Hex("")).isNotEmpty().hasSize(64);
    }
}
