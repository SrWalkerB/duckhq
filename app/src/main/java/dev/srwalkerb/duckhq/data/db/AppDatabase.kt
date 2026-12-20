package dev.srwalkerb.duckhq.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(entities = [ComicEntity::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun comicDao(): ComicDao
}

class Converters {
    @TypeConverter fun formatToString(v: ComicFormat): String = v.name
    @TypeConverter fun stringToFormat(v: String): ComicFormat = ComicFormat.valueOf(v)
    @TypeConverter fun sourceToString(v: MetadataSource): String = v.name
    @TypeConverter fun stringToSource(v: String): MetadataSource = MetadataSource.valueOf(v)
}
