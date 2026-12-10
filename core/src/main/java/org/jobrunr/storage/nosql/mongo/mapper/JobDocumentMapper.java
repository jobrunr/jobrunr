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
import org.jobrunr.storage.nosql.mongo.MongoDBStorageProvider;

import java.util.List;
import java.util.UUID;

import static java.util.Collections.singletonList;
import static org.jobrunr.storage.nosql.mongo.MongoDBStorageProvider.toMongoId;
import static org.jobrunr.storage.nosql.mongo.MongoUtils.toMicroSeconds;

public class JobDocumentMapper {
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

    public Document toUpdateDocument(Job job) {
        final Document document = new Document();
        document.put(Jobs.FIELD_VERSION, job.getVersion());
        document.put(Jobs.FIELD_JOB_AS_JSON, jobMapper.serializeJob(job));
        document.put(Jobs.FIELD_STATE, job.getState().name());
        document.put(Jobs.FIELD_UPDATED_AT, toMicroSeconds(job.getUpdatedAt()));
        if (job.getJobState() instanceof SchedulableState) {
            document.put(Jobs.FIELD_SCHEDULED_AT, toMicroSeconds(((SchedulableState) job.getJobState()).getScheduledAt()));
        }
        job.getRecurringJobId().ifPresent(recurringJobId -> document.put(Jobs.FIELD_RECURRING_JOB_ID, recurringJobId));
        return new Document("$set", document);
    }

    public UpdateOneModel<Document> toUpdateOneModel(Job job) {
        return toUpdateOneModel(job, false);
    }

    public UpdateOneModel<Document> toUpsertingUpdateOneModelThatPreventsInsert(Job job) {
        return toUpdateOneModel(job, true);
    }

    private UpdateOneModel<Document> toUpdateOneModel(Job job, boolean useUpsertWithoutInsert) {
        Document filterDocument = new Document();
        filterDocument.append(toMongoId(Jobs.FIELD_ID), job.getId());
        filterDocument.append(Jobs.FIELD_VERSION, (job.getVersion() - 1));

        //Update doc
        Document updateDocument = toUpdateDocument(job);
        if (useUpsertWithoutInsert) {
            // WHY: The compound index created in M008_UpdateJobsCollectionAddDeletedJobResurrectionGuardIndex rejects
            // a document that has two parallel arrays, this setting is rejected with CannotIndexParallelArrays.
            updateDocument.put("$setOnInsert", new Document(MongoDBStorageProvider.FIELD_DELETED_JOB_RESURRECTION_GUARD,
                    new Document("a", singletonList(1)).append("b", singletonList(1))));
        }

        //Update option
        UpdateOptions updateOptions = new UpdateOptions();
        updateOptions.upsert(useUpsertWithoutInsert); //if true, will create a new doc in case of unmatched find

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
