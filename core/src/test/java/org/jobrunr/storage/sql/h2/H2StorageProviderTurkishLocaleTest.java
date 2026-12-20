package org.jobrunr.storage.sql.h2;

import org.h2.jdbcx.JdbcDataSource;
import org.jobrunr.jobs.mappers.JobMapper;
import org.jobrunr.storage.BackgroundJobServerStatus;
import org.jobrunr.storage.StorageProvider;
import org.jobrunr.utils.mapper.jackson.JacksonJsonMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.jobrunr.storage.BackgroundJobServerStatusTestBuilder.aDefaultBackgroundJobServerStatus;

class H2StorageProviderTurkishLocaleTest {

    private Locale defaultLocale;
    private Locale defaultDisplayLocale;
    private Locale defaultFormatLocale;

    @BeforeEach
    void setTurkishDefaultLocale() {
        defaultLocale = Locale.getDefault();
        defaultDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY);
        defaultFormatLocale = Locale.getDefault(Locale.Category.FORMAT);
        // in Turkish, "ID".toLowerCase() gives "ıd" (dotless i), so H2's upper-case column labels must not be lower-cased with the default locale
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
    }

    @AfterEach
    void restoreDefaultLocale() {
        Locale.setDefault(defaultLocale);
        Locale.setDefault(Locale.Category.DISPLAY, defaultDisplayLocale);
        Locale.setDefault(Locale.Category.FORMAT, defaultFormatLocale);
    }

    @Test
    void readsColumnsContainingAnIWithTurkishDefaultLocale() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:/test-turkish-locale-columns;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("sa");
        StorageProvider storageProvider = new H2StorageProvider(dataSource);
        storageProvider.setJobMapper(new JobMapper(new JacksonJsonMapper()));

        BackgroundJobServerStatus serverStatus = aDefaultBackgroundJobServerStatus().withIsStarted().build();
        storageProvider.announceBackgroundJobServer(serverStatus);

        assertThat(storageProvider.getBackgroundJobServers())
                .singleElement()
                .satisfies(server -> {
                    assertThat(server.getId()).isEqualTo(serverStatus.getId());
                    assertThat(server.isRunning()).isTrue();
                });
    }
}
