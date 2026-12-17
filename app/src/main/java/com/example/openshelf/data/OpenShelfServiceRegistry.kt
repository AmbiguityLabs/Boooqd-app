package com.example.openshelf.data

import android.app.Application
import android.content.Context

/**
 * Application-scoped dependency container holding lazy singletons for networking,
 * caching, DataStore persistence, Supabase repositories, Worker client, and uploads.
 */
class OpenShelfServiceRegistry private constructor(application: Application) {
    val http: BoooqdHttpClient = BoooqdHttpClient(application)
    val cache: BoooqdCache = BoooqdCache(application)
    val store: LocalShelfStore = LocalShelfStore(application)
    val authRepo: SupabaseAuthRepository = SupabaseAuthRepository(http, store, cache)
    val catalogRepo: SupabaseCatalogRepository = SupabaseCatalogRepository(http, cache, authRepo)
    val communityRepo: SupabaseCommunityRepository = SupabaseCommunityRepository(
        http = http,
        cache = cache,
        store = store,
        authRepo = authRepo,
        catalogRepo = catalogRepo,
    )
    val workerClient: OpenShelfWorkerClient = OpenShelfWorkerClient(http, cache)
    val uploadCoordinator: UploadCoordinator = UploadCoordinator(
        context = application,
        authRepo = authRepo,
        catalogRepo = catalogRepo,
        communityRepo = communityRepo,
        workerClient = workerClient,
        cache = cache,
    )

    companion object {
        @Volatile
        private var instance: OpenShelfServiceRegistry? = null

        fun getInstance(context: Context): OpenShelfServiceRegistry {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: OpenShelfServiceRegistry(context.applicationContext as Application)
                    .also { instance = it }
            }
        }
    }
}
