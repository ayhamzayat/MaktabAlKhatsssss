package sy.alkhat.pos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [OperationEntity::class, CommissionBatchEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun operations(): OperationDao
    abstract fun batches(): CommissionBatchDao
}
