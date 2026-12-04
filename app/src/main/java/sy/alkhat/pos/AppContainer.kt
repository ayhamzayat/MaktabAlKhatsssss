package sy.alkhat.pos

import android.content.Context
import androidx.room.Room
import sy.alkhat.pos.data.local.AppDatabase
import sy.alkhat.pos.data.local.SecretStore
import sy.alkhat.pos.data.local.SettingsStore
import sy.alkhat.pos.data.telephony.SimRepository
import sy.alkhat.pos.data.telephony.UssdExecutor

class AppContainer(context: Context) {
    val db: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "alkhat.db",
    ).build()

    val settings = SettingsStore(context.applicationContext)
    val secrets = SecretStore(context.applicationContext)
    val sims = SimRepository(context.applicationContext)
    val ussd = UssdExecutor(context.applicationContext)
}
