package sy.alkhat.pos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationDao {
    @Insert
    suspend fun insert(item: OperationEntity): Long

    @Update
    suspend fun update(item: OperationEntity)

    @Query("SELECT * FROM operations ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OperationEntity>>

    @Query("SELECT * FROM operations WHERE id = :id")
    suspend fun get(id: Long): OperationEntity?

    @Query(
        """
        SELECT COALESCE(SUM(commission), 0) FROM operations
        WHERE demo = 0 AND status = 'SUCCESS' AND commissionState = 'DUE'
        """,
    )
    fun observeDueCommission(): Flow<Long>

    @Query(
        """
        SELECT * FROM operations
        WHERE demo = 0 AND status = 'SUCCESS' AND commissionState = 'DUE'
        ORDER BY createdAt ASC
        """,
    )
    suspend fun dueOperations(): List<OperationEntity>

    @Query(
        """
        UPDATE operations SET commissionState = :state, commissionSentAt = :sentAt
        WHERE id IN (:ids)
        """,
    )
    suspend fun markCommission(ids: List<Long>, state: String, sentAt: Long)
}

@Dao
interface CommissionBatchDao {
    @Insert
    suspend fun insert(item: CommissionBatchEntity): Long

    @Query("SELECT * FROM commission_batches ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CommissionBatchEntity>>
}
