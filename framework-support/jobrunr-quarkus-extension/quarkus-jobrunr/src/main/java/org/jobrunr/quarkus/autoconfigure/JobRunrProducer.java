package org.jobrunr.quarkus.autoconfigure;

import io.quarkus.arc.DefaultBean;
import io.quarkus.arc.lookup.LookupIfProperty;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jobrunr.configuration.JobRetentionConfiguration;
import org.jobrunr.jobs.details.CachingJobDetailsGenerator;
import org.jobrunr.jobs.details.JobDetailsGenerator;
import org.jobrunr.jobs.mappers.JobMapper;
import org.jobrunr.kotlin.utils.mapper.KotlinxSerializationJsonMapper;
import org.jobrunr.scheduling.JobRequestScheduler;
import org.jobrunr.scheduling.JobScheduler;
import org.jobrunr.storage.StorageProvider;
import org.jobrunr.utils.mapper.JsonMapper;
import org.jobrunr.utils.mapper.jackson.JacksonJsonMapper;
import org.jobrunr.utils.mapper.jackson3.Jackson3JsonMapper;
import org.jobrunr.utils.mapper.jsonb.JsonbJsonMapper;
import org.jobrunr.utils.reflection.ReflectionUtils;

import java.time.Duration;

import static java.util.Collections.emptyList;

@Singleton
public class JobRunrProducer {
    private final JobRunrRuntimeConfiguration jobRunrRuntimeConfiguration;

    @Inject
    JobRunrProducer(JobRunrRuntimeConfiguration jobRunrRuntimeConfiguration) {
        this.jobRunrRuntimeConfiguration = jobRunrRuntimeConfiguration;
    }

    @Produces
    @DefaultBean
    @Singleton
    public JobRetentionConfiguration getJobRetentionConfiguration() {
        Duration deleteSucceededJobsAfter = jobRunrRuntimeConfiguration.jobs().deleteSucceededJobsAfter().isPresent()
                ? jobRunrRuntimeConfiguration.jobs().deleteSucceededJobsAfter().get()
                : jobRunrRuntimeConfiguration.backgroundJobServer().deleteSucceededJobsAfter().orElse(JobRetentionConfiguration.DEFAULT_DELETE_SUCCEEDED_JOBS_DURATION);
        Duration permanentlyDeleteDeletedJobsAfter = jobRunrRuntimeConfiguration.jobs().permanentlyDeleteDeletedJobsAfter().isPresent()
                ? jobRunrRuntimeConfiguration.jobs().permanentlyDeleteDeletedJobsAfter().get()
                : jobRunrRuntimeConfiguration.backgroundJobServer().permanentlyDeleteDeletedJobsAfter().orElse(JobRetentionConfiguration.DEFAULT_PERMANENTLY_DELETE_JOBS_DURATION);
        return new JobRetentionConfiguration(deleteSucceededJobsAfter, permanentlyDeleteDeletedJobsAfter);
    }

    @Produces
    @DefaultBean
    @Singleton
    public JobDetailsGenerator jobDetailsGenerator() {
        final Class<? extends JobDetailsGenerator> jobDetailsGenerator = jobRunrRuntimeConfiguration.jobScheduler().jobDetailsGenerator().orElse(CachingJobDetailsGenerator.class);
        if (CachingJobDetailsGenerator.class.equals(jobDetailsGenerator)) {
            return new CachingJobDetailsGenerator();
        }
        return ReflectionUtils.newInstance(jobDetailsGenerator);
    }

    @Produces
    @DefaultBean
    @Singleton
    @LookupIfProperty(name = "quarkus.jobrunr.job-scheduler.enabled", stringValue = "true", lookupIfMissing = true)
    public JobScheduler jobScheduler(StorageProvider storageProvider, JobDetailsGenerator jobDetailsGenerator) {
        if (jobRunrRuntimeConfiguration.jobScheduler().enabled()) {
            return new JobScheduler(storageProvider, jobDetailsGenerator, emptyList());
        }
        return null;
    }

    @Produces
    @DefaultBean
    @Singleton
    @LookupIfProperty(name = "quarkus.jobrunr.job-scheduler.enabled", stringValue = "true", lookupIfMissing = true)
    public JobRequestScheduler jobRequestScheduler(StorageProvider storageProvider) {
        if (jobRunrRuntimeConfiguration.jobScheduler().enabled()) {
            return new JobRequestScheduler(storageProvider, emptyList());
        }
        return null;
    }

    @Produces
    @DefaultBean
    @Singleton
    public JobMapper jobMapper(JsonMapper jobRunrJsonMapper) {
        return new JobMapper(jobRunrJsonMapper);
    }


    public static class JobRunrJsonBJsonMapperProducer {
        @Produces
        @DefaultBean
        @Singleton
        public JsonMapper jobRunrJsonMapper() {
            return new JsonbJsonMapper();
        }

    }

    public static class JobRunrJackson2JsonMapperProducer {
        @Produces
        @DefaultBean
        @Singleton
        public JsonMapper jobRunrJsonMapper() {
            return new JacksonJsonMapper();
        }

    }

    public static class JobRunrJackson3JsonMapperProducer {
        @Produces
        @DefaultBean
        @Singleton
        public JsonMapper jobRunrJsonMapper() {
            return new Jackson3JsonMapper();
        }

    }

    public static class JobRunrKotlinxSerializationJsonMapperProducer {
        @Produces
        @DefaultBean
        @Singleton
        public JsonMapper jobRunrJsonMapper() {
            return new KotlinxSerializationJsonMapper();
        }

    }
}
