package dev.srwalkerb.duckhq.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ComicDao {
    @Query("SELECT * FROM comics WHERE hidden = 0 ORDER BY series COLLATE NOCASE, numberSort, fileName")
    fun observeAll(): Flow<List<ComicEntity>>

    @Query("SELECT COUNT(*) FROM comics")
    suspend fun count(): Int

    @Query("SELECT * FROM comics WHERE id = :id")
    fun observe(id: Long): Flow<ComicEntity?>

    @Query("SELECT * FROM comics WHERE id = :id")
    suspend fun get(id: Long): ComicEntity?

    @Query("SELECT * FROM comics WHERE uri = :uri")
    suspend fun byUri(uri: String): ComicEntity?

    @Query("SELECT * FROM comics WHERE series = :series AND hidden = 0 ORDER BY numberSort, fileName")
    fun observeSeries(series: String): Flow<List<ComicEntity>>

    @Query(
        """
        SELECT c.series AS series,
               COUNT(*) AS total,
               SUM(c.finished) AS readCount,
               SUM(CASE WHEN c.finished = 0 AND c.lastReadAt IS NULL THEN 1 ELSE 0 END) AS newCount,
               SUM(CASE WHEN c.finished = 0 AND c.lastReadAt IS NOT NULL THEN 1 ELSE 0 END) AS readingCount,
               MIN(c.year) AS minYear,
               MAX(c.year) AS maxYear,
               MAX(COALESCE(c.lastReadAt, c.addedAt)) AS recent,
               (SELECT c2.coverPath FROM comics c2 WHERE c2.series = c.series AND c2.hidden = 0 ORDER BY c2.numberSort, c2.fileName LIMIT 1) AS coverPath,
               (SELECT c3.id FROM comics c3 WHERE c3.series = c.series AND c3.hidden = 0 ORDER BY c3.numberSort, c3.fileName LIMIT 1) AS firstId,
               (SELECT c4.number FROM comics c4 WHERE c4.series = c.series AND c4.hidden = 0 ORDER BY c4.numberSort DESC LIMIT 1) AS firstNumber
        FROM comics c
        WHERE c.hidden = 0
        GROUP BY c.series
        ORDER BY recent DESC
        """
    )
    fun observeSeriesSummaries(): Flow<List<SeriesSummary>>

    @Query("SELECT * FROM comics WHERE lastReadAt IS NOT NULL AND finished = 0 AND hidden = 0 ORDER BY lastReadAt DESC")
    fun observeInProgress(): Flow<List<ComicEntity>>

    @Query("SELECT * FROM comics WHERE finished = 1 AND hidden = 0 ORDER BY lastReadAt DESC LIMIT 12")
    fun observeRecentlyFinished(): Flow<List<ComicEntity>>

    @Query(
        """
        SELECT * FROM comics
        WHERE hidden = 0 AND (series LIKE '%' || :q || '%' OR fileName LIKE '%' || :q || '%'
           OR scanGroup LIKE '%' || :q || '%' OR writer LIKE '%' || :q || '%'
           OR artist LIKE '%' || :q || '%' OR CAST(year AS TEXT) = :q)
        ORDER BY series COLLATE NOCASE, numberSort
        """
    )
    fun search(q: String): Flow<List<ComicEntity>>

    @Query("SELECT id, uri, lastModified, sizeBytes FROM comics WHERE sourceUri = :source")
    suspend fun fingerprints(source: String): List<Fingerprint>

    /** "nome|tamanho" das HQs que vieram de outra origem, para não duplicar na busca no celular inteiro. */
    @Query("SELECT fileName || '|' || sizeBytes FROM comics WHERE sourceUri IS NULL OR sourceUri != :source")
    suspend fun fileKeysOutside(source: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(comic: ComicEntity): Long

    @Update
    suspend fun update(comic: ComicEntity)

    @Query("UPDATE comics SET currentPage = :page, lastReadAt = :at, finished = :finished WHERE id = :id")
    suspend fun saveProgress(id: Long, page: Int, at: Long, finished: Boolean)

    @Query("UPDATE comics SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE comics SET finished = 1, lastReadAt = :at WHERE id = :id")
    suspend fun markRead(id: Long, at: Long)

    @Query("UPDATE comics SET finished = 0, currentPage = 0, lastReadAt = NULL WHERE id = :id")
    suspend fun markUnread(id: Long)

    @Query("SELECT * FROM comics WHERE hidden = 1 ORDER BY series COLLATE NOCASE, numberSort, fileName")
    fun observeHidden(): Flow<List<ComicEntity>>

    @Query("SELECT COUNT(*) FROM comics WHERE hidden = 1")
    fun observeHiddenCount(): Flow<Int>

    @Query("UPDATE comics SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("UPDATE comics SET hidden = 1 WHERE series = :series")
    suspend fun hideSeries(series: String)

    @Query("UPDATE comics SET hidden = 0 WHERE hidden = 1")
    suspend fun unhideAll()

    @Query("DELETE FROM comics WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)

    @Query("SELECT coverPath FROM comics WHERE sourceUri = :source")
    suspend fun coversOf(source: String): List<String?>

    @Query("DELETE FROM comics WHERE sourceUri = :source")
    suspend fun deleteSource(source: String)
}
