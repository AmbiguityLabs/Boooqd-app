package com.example.openshelf.model

import androidx.compose.runtime.Immutable

@Immutable
data class RemoteAppConfig(
    val ok: Boolean = true,
    val version: String = "",
    val maxUploadMb: Int = 500,
    val proxyMaxMb: Int = 95,
    val allowAnon: Boolean = false,
    val edgeCache: Boolean = true,
    val deviceCacheSec: Int = 7 * 24 * 3600,
    val turnstileSitekey: String = "",
    val googleClientId: String? = null,
    val turnstileDownload: Boolean = false,
    val turnstileRead: Boolean = false,
    val turnstileUpload: Boolean = false,
    val uploadTtlSec: Int = 6 * 3600,
    val downloadTtlSec: Int = 12 * 3600,
    val readStrictRange: Boolean = true,
    val readMaxChunkMb: Double = 1.0,
    val readTicketTtlSec: Int = 2 * 3600,
    val quotaDlPerDay: Int = 30,
    val quotaViewPerDay: Int = 100,
    val quotaUploadsPerUserDay: Int = 20,
    val quotaMaxPending: Int = 10,
)

@Immutable
data class SiteSettings(
    val siteName: String = "Boooqd",
    val siteLogoUrl: String? = null,
    val siteTagline: String? = null,
    val siteHideTitle: Boolean = false,
    val googleClientId: String? = null,
    val maintenanceMode: Boolean = false,
    val registrationOpen: Boolean = true,
    val uploadsEnabled: Boolean = true,
    val reviewsEnabled: Boolean = true,
    val maxUploadMb: Int = 500,
    val dailyJobsPerUser: Int = 20,
)

sealed interface UploadPlan {
    data class Single(
        val url: String,
        val headers: Map<String, String> = emptyMap(),
        val canProxy: Boolean = false,
        val psig: String? = null,
        val pexp: Long = 0L,
        val proxyMax: Long = 0L,
    ) : UploadPlan

    data class Multi(
        val chunkBytes: Long,
        val urls: List<String>,
        val canProxy: Boolean = false,
        val psigs: List<String> = emptyList(),
        val pexp: Long = 0L,
        val proxyMax: Long = 0L,
    ) : UploadPlan

    data object Exists : UploadPlan
}

data class UploadInitResponse(
    val token: String,
    val sessionExp: Long = 0L,
    val plan: UploadPlan,
)

data class UploadCompleteResponse(
    val ok: Boolean,
    val bookId: String,
    val status: String,
    val isPrivate: Boolean = false,
    val repo: String = "",
    val path: String = "",
    val size: Long = 0L,
    val sha256: String = "",
    val name: String = "",
    val url: String = "",
)

@Immutable
data class CollectionBookItem(
    val collectionId: String,
    val bookId: String,
    val position: Int = 0,
    val volumeLabel: String? = null,
    val curatorNote: String? = null,
    val addedAt: String = "",
    val book: Book,
)

@Immutable
data class AuthorDirectoryPage(
    val items: List<AuthorSummary> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
)

@Immutable
data class HfAccountInfo(
    val label: String,
    val repo: String,
    val endpoint: String = "https://huggingface.co",
    val isPrimary: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: String = "",
)
