package com.ggl.girlguylove.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    @TypeConverter
    fun fromPurchaseLedgerState(value: PurchaseLedgerState): String = value.name

    @TypeConverter
    fun toPurchaseLedgerState(value: String): PurchaseLedgerState = PurchaseLedgerState.valueOf(value)
}

@Database(
    entities = [MissionEntity::class, FlowerRecordEntity::class, PurchaseLedgerEntity::class],
    version = 3,
    exportSchema = true
)
@TypeConverters(GglTypeConverters::class)
abstract class GglDatabase : RoomDatabase() {
    abstract fun missionDao(): MissionDao
    abstract fun flowerDao(): FlowerDao
    abstract fun purchaseLedgerDao(): PurchaseLedgerDao

    companion object {
        @Volatile
        private var instance: GglDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE flowers ADD COLUMN giftKind TEXT NOT NULL DEFAULT 'FLOWER'")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_ledger (
                        purchaseTokenHash TEXT NOT NULL PRIMARY KEY,
                        orderId TEXT NOT NULL,
                        productId TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        actionKind TEXT NOT NULL,
                        state TEXT NOT NULL,
                        metadataJson TEXT NOT NULL DEFAULT '',
                        rawToken TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): GglDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GglDatabase::class.java,
                    "ggl_database"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build().also { instance = it }
            }
    }
}
