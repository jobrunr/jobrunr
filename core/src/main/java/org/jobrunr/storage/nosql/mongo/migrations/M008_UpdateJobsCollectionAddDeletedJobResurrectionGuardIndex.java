package org.jobrunr.storage.nosql.mongo.migrations;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import org.bson.Document;
import org.jobrunr.storage.StorageProviderUtils.Jobs;
import org.jobrunr.storage.nosql.mongo.MongoDBStorageProvider;

import static com.mongodb.client.model.Indexes.ascending;
import static com.mongodb.client.model.Indexes.compoundIndex;
import static org.jobrunr.storage.StorageProviderUtils.elementPrefixer;

public class M008_UpdateJobsCollectionAddDeletedJobResurrectionGuardIndex extends MongoMigration {

    @Override
    public void runMigration(MongoDatabase jobrunrDatabase, String collectionPrefix) {
        String collectionName = elementPrefixer(collectionPrefix, Jobs.NAME);
        MongoCollection<Document> jobCollection = jobrunrDatabase.getCollection(collectionName, Document.class);

        // WHY: we're using an upsert to update jobs in order to easily and safely detect concurrently updated jobs.
        // JobDocumentMapper sets the deletedJobResurrectionGuard on insert only, to an object with two arrays. This
        // compound index rejects such an insert with CannotIndexParallelArrays, so an upsert that does not match a
        // job (a lost optimistic lock or a concurrently deleted job) cannot resurrect that job.
        createIndex(jobCollection,
                compoundIndex(
                        ascending(MongoDBStorageProvider.FIELD_DELETED_JOB_RESURRECTION_GUARD + ".a"),
                        ascending(MongoDBStorageProvider.FIELD_DELETED_JOB_RESURRECTION_GUARD + ".b")),
                new IndexOptions().name("deletedJobResurrectionGuardIdx"));
    }
}
