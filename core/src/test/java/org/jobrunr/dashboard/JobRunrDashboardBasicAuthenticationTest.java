package org.jobrunr.dashboard;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jobrunr.dashboard.JobRunrDashboardWebServer.credentialsMatch;

class JobRunrDashboardBasicAuthenticationTest {

    @Test
    void acceptsMatchingUsernameAndPassword() {
        assertThat(credentialsMatch("admin", "s3cret", "admin", "s3cret")).isTrue();
    }

    @Test
    void rejectsWrongUsername() {
        assertThat(credentialsMatch("admin", "s3cret", "attacker", "s3cret")).isFalse();
    }

    @Test
    void rejectsWrongPassword() {
        assertThat(credentialsMatch("admin", "s3cret", "admin", "wrong")).isFalse();
    }

    @Test
    void rejectsWrongUsernameAndPassword() {
        assertThat(credentialsMatch("admin", "s3cret", "attacker", "wrong")).isFalse();
    }

    @Test
    void rejectsWhenProvidedCredentialsAreNull() {
        assertThat(credentialsMatch("admin", "s3cret", null, null)).isFalse();
    }
}
