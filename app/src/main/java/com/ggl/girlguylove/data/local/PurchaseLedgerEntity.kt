package com.ggl.girlguylove.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest

enum class PurchaseLedgerState {
    PENDING,
    PURCHASED,
    REWARD_GRANTED,
    CONSUMPTION_PENDING,
    COMPLETED,
    FAILED
}

@Entity(tableName = "purchase_ledger")
data class PurchaseLedgerEntity(
    @PrimaryKey val purchaseTokenHash: String,
    val orderId: String,
    val productId: String,
    val quantity: Int,
    val actionKind: String,
    val state: PurchaseLedgerState,
    val metadataJson: String = "",
    val rawToken: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    companion object {
        fun hashToken(token: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}

interface PurchaseLedgerStore {
    suspend fun getByTokenHash(tokenHash: String): PurchaseLedgerEntity?
    suspend fun getByOrderId(orderId: String): PurchaseLedgerEntity?
    suspend fun getUnfinished(): List<PurchaseLedgerEntity>
    suspend fun insertIgnore(entry: PurchaseLedgerEntity): Long
    suspend fun updateState(tokenHash: String, state: PurchaseLedgerState, updatedAtMillis: Long)
}

@Dao
interface PurchaseLedgerDao {
    @Query("SELECT * FROM purchase_ledger ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<PurchaseLedgerEntity>>

    @Query("SELECT * FROM purchase_ledger WHERE purchaseTokenHash = :tokenHash LIMIT 1")
    suspend fun getByTokenHash(tokenHash: String): PurchaseLedgerEntity?

    @Query("SELECT * FROM purchase_ledger WHERE orderId = :orderId LIMIT 1")
    suspend fun getByOrderId(orderId: String): PurchaseLedgerEntity?

    @Query(
        "SELECT * FROM purchase_ledger WHERE state IN ('PENDING', 'PURCHASED', 'REWARD_GRANTED', 'CONSUMPTION_PENDING') ORDER BY createdAtMillis ASC"
    )
    suspend fun getUnfinished(): List<PurchaseLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entry: PurchaseLedgerEntity): Long

    @Query("UPDATE purchase_ledger SET state = :state, updatedAtMillis = :updatedAtMillis WHERE purchaseTokenHash = :tokenHash")
    suspend fun updateState(tokenHash: String, state: PurchaseLedgerState, updatedAtMillis: Long)
}

class RoomPurchaseLedgerStore(private val dao: PurchaseLedgerDao) : PurchaseLedgerStore {
    override suspend fun getByTokenHash(tokenHash: String): PurchaseLedgerEntity? =
        dao.getByTokenHash(tokenHash)

    override suspend fun getByOrderId(orderId: String): PurchaseLedgerEntity? =
        dao.getByOrderId(orderId)

    override suspend fun getUnfinished(): List<PurchaseLedgerEntity> =
        dao.getUnfinished()

    override suspend fun insertIgnore(entry: PurchaseLedgerEntity): Long =
        dao.insertIgnore(entry)

    override suspend fun updateState(tokenHash: String, state: PurchaseLedgerState, updatedAtMillis: Long) {
        dao.updateState(tokenHash, state, updatedAtMillis)
    }
}
