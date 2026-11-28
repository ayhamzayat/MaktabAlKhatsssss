package sy.alkhat.pos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "operations")
data class OperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val recipient: String,
    val operator: String,
    val service: String,
    val amount: Long,
    val commission: Long,
    val commissionPercent: Double,
    val codeId: String,
    val ussd: String,
    val ussdMode: String,
    val simSubscriptionId: Int,
    val simLabel: String,
    val status: String,
    val ussdResponse: String,
    val demo: Boolean,
    val commissionState: String,
    val commissionSentAt: Long?,
)

@Entity(tableName = "commission_batches")
data class CommissionBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val amount: Long,
    val destination: String,
    val simLabel: String,
    val note: String,
    val state: String,
)
