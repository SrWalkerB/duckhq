package dev.srwalkerb.duckhq.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ComicFormat { ZIP, RAR, PDF, FOLDER }

enum class MetadataSource { COMIC_INFO, FILENAME, MANUAL }

@Entity(
    tableName = "comics",
    indices = [Index(value = ["uri"], unique = true), Index("series"), Index("sourceUri")],
)
data class ComicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Uri do arquivo (ou da pasta de imagens). */
    val uri: String,
    /** Pasta escolhida pelo usuário de onde o arquivo veio; null para arquivos abertos avulsos. */
    val sourceUri: String?,
    val fileName: String,
    val format: ComicFormat,
    val sizeBytes: Long,
    val lastModified: Long,
    val series: String,
    val number: String?,
    val numberSort: Double,
    val year: Int?,
    val scanGroup: String?,
    val writer: String?,
    val artist: String?,
    val summary: String?,
    val pageCount: Int,
    val currentPage: Int = 0,
    val lastReadAt: Long? = null,
    val finished: Boolean = false,
    val favorite: Boolean = false,
    val addedAt: Long,
    val metadataSource: MetadataSource,
    val hasComicInfo: Boolean,
    val coverPath: String?,
    val needsReview: Boolean,
    /** Escondida da biblioteca pelo usuário (ex.: um .zip que não é HQ). */
    @androidx.room.ColumnInfo(defaultValue = "0") val hidden: Boolean = false,
) {
    val displayTitle: String
        get() = if (number.isNullOrBlank()) series else "$series #${number.padStart(2, '0')}"

    val progress: Float
        get() = when {
            finished -> 1f
            pageCount <= 1 -> 0f
            else -> (currentPage + 1).toFloat() / pageCount
        }

    val isNew: Boolean get() = !finished && lastReadAt == null
    val isReading: Boolean get() = !finished && lastReadAt != null
}

data class SeriesSummary(
    val series: String,
    val total: Int,
    val readCount: Int,
    val newCount: Int,
    val readingCount: Int,
    val minYear: Int?,
    val maxYear: Int?,
    val recent: Long,
    val coverPath: String?,
    val firstId: Long,
    val firstNumber: String?,
) {
    val progress: Float get() = if (total == 0) 0f else readCount.toFloat() / total
}

data class Fingerprint(val id: Long, val uri: String, val lastModified: Long, val sizeBytes: Long)
