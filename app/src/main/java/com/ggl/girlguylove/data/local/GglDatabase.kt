package com.ggl.girlguylove.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType

class GglTypeConverters {
    @TypeConverter
    fun fromMissionType(value: MissionType): String = value.name

    @TypeConverter
    fun toMissionType(value: String): MissionType = MissionType.valueOf(value)

    @TypeConverter
    fun fromMissionStatus(value: MissionStatus): String = value.name

    @TypeConverter
    fun toMissionStatus(value: String): MissionStatus = MissionStatus.valueOf(value)

    @TypeConverter
    fun fromFlowerDirection(value: FlowerDirection): String = value.name

    @TypeConverter
    fun toFlowerDirection(value: String): FlowerDirection = FlowerDirection.valueOf(value)

    @TypeConverter
    fun fromGiftKind(value: GiftKind): String = value.name

    @TypeConverter
    fun toGiftKind(value: String): GiftKind = GiftKind.valueOf(value)
}

@Database(
    entities = [MissionEntity::class, FlowerRecordEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(GglTypeConverters::class)
abstract class GglDatabase : RoomDatabase() {
    abstract fun missionDao(): MissionDao
    abstract fun flowerDao(): FlowerDao

    companion object {
        @Volatile
        private var instance: GglDatabase? = null

        fun getInstance(context: Context): GglDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GglDatabase::class.java,
                    "ggl_database"
                ).fallbackToDestructiveMigration(true)
                    .build().also { instance = it }
            }
    }
}
