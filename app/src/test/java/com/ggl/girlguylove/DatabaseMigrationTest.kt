package com.ggl.girlguylove

import com.ggl.girlguylove.data.local.FlowerRecordEntity
import com.ggl.girlguylove.data.local.GglDatabase
import com.ggl.girlguylove.data.local.GglTypeConverters
import com.ggl.girlguylove.data.local.PurchaseLedgerEntity
import com.ggl.girlguylove.data.local.PurchaseLedgerState
import com.ggl.girlguylove.domain.GiftKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseMigrationTest {

    @Test
    fun `explicit migrations cover versions 1 to 2 and 2 to 3 without destructive gaps`() {
        assertEquals(1, GglDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, GglDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, GglDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, GglDatabase.MIGRATION_2_3.endVersion)
    }

    @Test
    fun `type converters and purchase ledger token hashing are deterministic`() {
        val conv = GglTypeConverters()
        PurchaseLedgerState.entries.forEach { state ->
            assertEquals(state, conv.toPurchaseLedgerState(conv.fromPurchaseLedgerState(state)))
        }
        GiftKind.entries.forEach { kind ->
            assertEquals(kind, conv.toGiftKind(conv.fromGiftKind(kind)))
        }

        val h1 = PurchaseLedgerEntity.hashToken("sensitive_play_token_abc")
        val h2 = PurchaseLedgerEntity.hashToken("sensitive_play_token_abc")
        val h3 = PurchaseLedgerEntity.hashToken("other_token")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertTrue(!h1.contains("sensitive"))

        // Backwards compatibility check: default GiftKind on FlowerRecordEntity remains FLOWER
        val record = FlowerRecordEntity(
            orderId = "legacy_1",
            quantity = 3,
            counterpartyName = "Noora",
            note = "",
            direction = com.ggl.girlguylove.domain.FlowerDirection.SENT,
            createdAtMillis = 1234L
        )
        assertEquals(GiftKind.FLOWER, record.giftKind)
    }
}
