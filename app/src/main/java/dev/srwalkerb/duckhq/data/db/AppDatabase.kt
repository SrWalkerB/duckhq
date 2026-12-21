package dev.srwalkerb.duckhq.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ComicEntity::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun comicDao(): ComicDao
}

/** v2: coluna "hidden" para ocultar arquivos da biblioteca, sem perder o que já foi organizado. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE comics ADD COLUMN hidden INTEGER NOT NULL DEFAULT 0")
    }
}

class Converters {
    @TypeConverter fun formatToString(v: ComicFormat): String = v.name
    @TypeConverter fun stringToFormat(v: String): ComicFormat = ComicFormat.valueOf(v)
    @TypeConverter fun sourceToString(v: MetadataSource): String = v.name
    @TypeConverter fun stringToSource(v: String): MetadataSource = MetadataSource.valueOf(v)
}
