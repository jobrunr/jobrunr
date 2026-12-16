package org.jobrunr.storage.nosql.mongo.mapper;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.UpdateOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.jobrunr.jobs.Job;
import org.jobrunr.jobs.RecurringJob;
import org.jobrunr.jobs.mappers.JobMapper;
import org.jobrunr.jobs.states.SchedulableState;
import org.jobrunr.storage.StorageProviderUtils.Jobs;
import org.jobrunr.storage.StorageProviderUtils.RecurringJobs;

import java.util.List;
import java.util.UUID;

import static org.jobrunr.storage.nosql.mongo.MongoDBStorageProvider.toMongoId;
import static org.jobrunr.storage.nosql.mongo.MongoUtils.toMicroSeconds;

public class JobDocumentMapper {

    /**
     * Random token written by a bulk update of job documents. It identifies which {@code save(List<Job>)} call wrote a
     * document, which {@code updatedAt} cannot do when two writers use the same microsecond.
     */
    public static final String FIELD_LAST_WRITE_TOKEN = "lastWriteToken";

    private final JobMapper jobMapper;

    public JobDocumentMapper(JobMapper jobMapper) {
        this.jobMapper = jobMapper;
    }

    public Document toInsertDocument(Job job) {
        final Document document = new Document();
        document.put(toMongoId(Jobs.FIELD_ID), job.getId());
        document.put(Jobs.FIELD_VERSION, job.getVersion());
        document.put(Jobs.FIELD_JOB_AS_JSON, jobMapper.serializeJob(job));
        document.put(Jobs.FIELD_JOB_SIGNATURE, job.getJobSignature());
        document.put(Jobs.FIELD_STATE, job.getState().name());
        document.put(Jobs.FIELD_CREATED_AT, toMicroSeconds(job.getCreatedAt()));
        document.put(Jobs.FIELD_UPDATED_AT, toMicroSeconds(job.getUpdatedAt()));
        if (job.getJobState() instanceof SchedulableState) {
            document.put(Jobs.FIELD_SCHEDULED_AT, toMicroSeconds(((SchedulableState) job.getJobState()).getScheduledAt()));
        }
        job.getRecurringJobId().ifPresent(recurringJobId -> document.put(Jobs.FIELD_RECURRING_JOB_ID, recurringJobId));
        return document;
    }

    public Document toUpdateDocument(Job job, String writeToken) {
        final Document document = new Document();
        document.put(Jobs.FIELD_VERSION, job.getVersion());
        document.put(Jobs.FIELD_JOB_AS_JSON, jobMapper.serializeJob(job));
        document.put(Jobs.FIELD_STATE, job.getState().name());
        document.put(Jobs.FIELD_UPDATED_AT, toMicroSeconds(job.getUpdatedAt()));
        if (writeToken != null) {
            document.put(FIELD_LAST_WRITE_TOKEN, writeToken);
        }
        if (job.getJobState() instanceof SchedulableState) {
            document.put(Jobs.FIELD_SCHEDULED_AT, toMicroSeconds(((SchedulableState) job.getJobState()).getScheduledAt()));
        }
        job.getRecurringJobId().ifPresent(recurringJobId -> document.put(Jobs.FIELD_RECURRING_JOB_ID, recurringJobId));
        return new Document("$set", document);
    }

    public UpdateOneModel<Document> toUpdateOneModel(Job job) {
        return toUpdateOneModel(job, null);
    }

    public UpdateOneModel<Document> toUpdateOneModel(Job job, String writeToken) {
        Document filterDocument = new Document();
        filterDocument.append(toMongoId(Jobs.FIELD_ID), job.getId());
        filterDocument.append(Jobs.FIELD_VERSION, (job.getVersion() - 1));

        //Update doc
        Document updateDocument = toUpdateDocument(job, writeToken);

        //Update option
        UpdateOptions updateOptions = new UpdateOptions();
        updateOptions.upsert(false); //if true, will create a new doc in case of unmatched find

        return new UpdateOneModel<>(filterDocument, updateDocument, updateOptions);
    }

    public Job toJob(Document document) {
        return jobMapper.deserializeJob(document.get(Jobs.FIELD_JOB_AS_JSON).toString());
    }

    public Document toInsertDocument(RecurringJob recurringJob) {
        final Document document = new Document();
        document.put(toMongoId(RecurringJobs.FIELD_ID), recurringJob.getId());
        document.put(RecurringJobs.FIELD_VERSION, recurringJob.getVersion());
        document.put(RecurringJobs.FIELD_JOB_AS_JSON, jobMapper.serializeRecurringJob(recurringJob));
        document.put(RecurringJobs.FIELD_CREATED_AT, recurringJob.getCreatedAt().toEpochMilli());
        return document;
    }

    public Bson byId(List<UUID> ids) {
        return Filters.in(toMongoId(Jobs.FIELD_ID), ids);
    }

    public RecurringJob toRecurringJob(Document document) {
        return jobMapper.deserializeRecurringJob(document.get(RecurringJobs.FIELD_JOB_AS_JSON).toString());
    }
}
