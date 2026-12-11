package com.ggl.girlguylove.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ggl.girlguylove.domain.FlowerDirection
import com.ggl.girlguylove.domain.GiftKind
import com.ggl.girlguylove.domain.MissionStatus
import com.ggl.girlguylove.domain.MissionType

@Entity(tableName = "missions")
data class MissionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val fromName: String,
    val type: MissionType,
    val status: MissionStatus,
    val targetLat: Double? = null,
    val targetLng: Double? = null,
    val locationLabel: String? = null,
    val radiusMeters: Int = 100,
    val shareUrl: String? = null,
    val ackUrl: String? = null,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
)

@Entity(tableName = "flowers")
data class FlowerRecordEntity(
    @PrimaryKey val orderId: String,
    val quantity: Int,
    val counterpartyName: String,
    val note: String,
    val direction: FlowerDirection,
    val giftKind: GiftKind = GiftKind.FLOWER,
    val shareUrl: String? = null,
    val createdAtMillis: Long
)
