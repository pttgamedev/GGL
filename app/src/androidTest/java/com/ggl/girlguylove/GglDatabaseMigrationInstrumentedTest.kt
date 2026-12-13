package com.ggl.girlguylove

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ggl.girlguylove.data.local.GglDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented Room migration tests using AndroidX [MigrationTestHelper] and exported v3 schema.
 *
 * Note on schema provenance:
 * - Exported KSP schema JSON is available starting at version 3 (`schemas/.../3.json`).
 * - Version 2 schema comes verbatim from initial commit `e023384` (`Entities.kt` + `GglDatabase.kt`).
 * - Version 1 SQLite fixture is reconstructed from v2 minus the `giftKind` column added by `MIGRATION_1_2`.
 */
@RunWith(AndroidJUnit4::class)
class GglDatabaseMigrationInstrumentedTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        GglDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private fun createLegacySqliteDb(dbName: String, version: Int, onCreateSql: (SupportSQLiteDatabase) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) = onCreateSql(db)
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(config)
        openHelper.writableDatabase.close()
        openHelper.close()
    }

    @Test
    fun migrate1To3_preservesHistoricalMissionsAndFlowersWithDefaults() {
        val dbName = "migration_test_1_to_3"
        createLegacySqliteDb(dbName, version = 1) { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `missions` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `fromName` TEXT NOT NULL, `type` TEXT NOT NULL, `status` TEXT NOT NULL, `targetLat` REAL, `targetLng` REAL, `locationLabel` TEXT, `radiusMeters` INTEGER NOT NULL, `shareUrl` TEXT, `ackUrl` TEXT, `createdAtMillis` INTEGER NOT NULL, `completedAtMillis` INTEGER, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `flowers` (`orderId` TEXT NOT NULL, `quantity` INTEGER NOT NULL, `counterpartyName` TEXT NOT NULL, `note` TEXT NOT NULL, `direction` TEXT NOT NULL, `shareUrl` TEXT, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`orderId`))"
            )
            db.execSQL(
                "INSERT INTO missions (id, title, description, fromName, type, status, targetLat, targetLng, locationLabel, radiusMeters, shareUrl, ackUrl, createdAtMillis, completedAtMillis) VALUES ('m_v1', 'Kukka-keikka', 'Tuo kukkia', 'Noora', 'RECEIVED_PARTNER', 'COMPLETED', 60.1699, 24.9384, 'Kamppi', 120, 'https://pttgamedev.github.io/GGL/m/#d=abc', NULL, 1700000000000, 1700000500000)"
            )
            db.execSQL(
                "INSERT INTO flowers (orderId, quantity, counterpartyName, note, direction, shareUrl, createdAtMillis) VALUES ('fl_v1', 3, 'Noora', 'Hyvää iltaa', 'SENT', 'https://pttgamedev.github.io/GGL/m/#d=fl', 1700000600000)"
            )
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            GglDatabase.MIGRATION_1_2,
            GglDatabase.MIGRATION_2_3
        )

        migratedDb.query("SELECT id, title, targetLat, targetLng, radiusMeters, status FROM missions WHERE id='m_v1'").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals("Kukka-keikka", c.getString(1))
            assertEquals(60.1699, c.getDouble(2), 0.0001)
            assertEquals(24.9384, c.getDouble(3), 0.0001)
            assertEquals(120, c.getInt(4))
            assertEquals("COMPLETED", c.getString(5))
        }

        migratedDb.query("SELECT orderId, quantity, giftKind FROM flowers WHERE orderId='fl_v1'").use { c ->
            assertEquals(1, c.count)
            c.moveToFirst()
            assertEquals(3, c.getInt(1))
            assertEquals("FLOWER", c.getString(2))
        }

        migratedDb.query("SELECT COUNT(*) FROM purchase_ledger").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
        migratedDb.close()
    }

    @Test
    fun migrate2To3_preservesPintsAndAddsPurchaseLedger() {
        val dbName = "migration_test_2_to_3"
        createLegacySqliteDb(dbName, version = 2) { db ->
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `missions` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `fromName` TEXT NOT NULL, `type` TEXT NOT NULL, `status` TEXT NOT NULL, `targetLat` REAL, `targetLng` REAL, `locationLabel` TEXT, `radiusMeters` INTEGER NOT NULL, `shareUrl` TEXT, `ackUrl` TEXT, `createdAtMillis` INTEGER NOT NULL, `completedAtMillis` INTEGER, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `flowers` (`orderId` TEXT NOT NULL, `quantity` INTEGER NOT NULL, `counterpartyName` TEXT NOT NULL, `note` TEXT NOT NULL, `direction` TEXT NOT NULL, `giftKind` TEXT NOT NULL, `shareUrl` TEXT, `createdAtMillis` INTEGER NOT NULL, PRIMARY KEY(`orderId`))"
            )
            db.execSQL(
                "INSERT INTO missions (id, title, description, fromName, type, status, targetLat, targetLng, locationLabel, radiusMeters, shareUrl, ackUrl, createdAtMillis, completedAtMillis) VALUES ('m_v2', 'Sali', '20 punnerrusta', 'Mikko', 'SOLO', 'PENDING', NULL, NULL, NULL, 100, NULL, NULL, 1710000000000, NULL)"
            )
            db.execSQL(
                "INSERT INTO flowers (orderId, quantity, counterpartyName, note, direction, giftKind, shareUrl, createdAtMillis) VALUES ('pt_v2', 2, 'Mikko', 'Kippis', 'RECEIVED', 'PINT', NULL, 1710000100000)"
            )
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            GglDatabase.MIGRATION_2_3
        )

        migratedDb.query("SELECT id, completedAtMillis FROM missions WHERE id='m_v2'").use { c ->
            c.moveToFirst()
            assertNull(c.getString(1))
        }
        migratedDb.query("SELECT giftKind FROM flowers WHERE orderId='pt_v2'").use { c ->
            c.moveToFirst()
            assertEquals("PINT", c.getString(0))
        }
        migratedDb.close()
    }
}
