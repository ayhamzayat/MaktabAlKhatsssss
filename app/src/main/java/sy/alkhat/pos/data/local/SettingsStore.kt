package sy.alkhat.pos.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import sy.alkhat.pos.domain.DefaultCodes
import sy.alkhat.pos.domain.UssdCode
import sy.alkhat.pos.domain.UssdMode

private val Context.dataStore by preferencesDataStore("alkhat_settings")

data class AppSettings(
    val termsAccepted: Boolean,
    val demoMode: Boolean,
    val commissionPercent: Double,
    val commissionAccount: String,
    val ownerName: String,
    val syriatelSubId: Int,
    val mtnSubId: Int,
    val codes: List<UssdCode>,
)

class SettingsStore(private val context: Context) {
    val flow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            termsAccepted = prefs[Keys.TERMS] ?: false,
            demoMode = prefs[Keys.DEMO] ?: true,
            commissionPercent = prefs[Keys.PERCENT] ?: 2.0,
            commissionAccount = prefs[Keys.ACCOUNT] ?: "",
            ownerName = prefs[Keys.OWNER] ?: "صاحب التطبيق",
            syriatelSubId = prefs[Keys.SY_SUB] ?: -1,
            mtnSubId = prefs[Keys.MTN_SUB] ?: -1,
            codes = DefaultCodes.all.map { def ->
                def.copy(
                    template = prefs[codeKey(def.id)] ?: def.template,
                    enabled = prefs[enabledKey(def.id)] ?: def.enabled,
                    mode = prefs[modeKey(def.id)]?.let {
                        runCatching { UssdMode.valueOf(it) }.getOrDefault(def.mode)
                    } ?: def.mode,
                )
            },
        )
    }

    suspend fun acceptTerms() {
        context.dataStore.edit { it[Keys.TERMS] = true }
    }

    suspend fun setDemo(value: Boolean) {
        context.dataStore.edit { it[Keys.DEMO] = value }
    }

    suspend fun setPercent(value: Double) {
        context.dataStore.edit { it[Keys.PERCENT] = value }
    }

    suspend fun setAccount(value: String) {
        context.dataStore.edit { it[Keys.ACCOUNT] = value.filter { ch -> ch.isDigit() } }
    }

    suspend fun setOwner(value: String) {
        context.dataStore.edit { it[Keys.OWNER] = value }
    }

    suspend fun setSyriatelSub(id: Int) {
        context.dataStore.edit { it[Keys.SY_SUB] = id }
    }

    suspend fun setMtnSub(id: Int) {
        context.dataStore.edit { it[Keys.MTN_SUB] = id }
    }

    suspend fun setCodeTemplate(id: String, template: String) {
        context.dataStore.edit { it[codeKey(id)] = template }
    }

    suspend fun setCodeEnabled(id: String, enabled: Boolean) {
        context.dataStore.edit { it[enabledKey(id)] = enabled }
    }

    private object Keys {
        val TERMS = booleanPreferencesKey("terms")
        val DEMO = booleanPreferencesKey("demo")
        val PERCENT = doublePreferencesKey("percent")
        val ACCOUNT = stringPreferencesKey("account")
        val OWNER = stringPreferencesKey("owner")
        val SY_SUB = intPreferencesKey("sy_sub")
        val MTN_SUB = intPreferencesKey("mtn_sub")
    }

    private fun codeKey(id: String): Preferences.Key<String> = stringPreferencesKey("code_$id")
    private fun enabledKey(id: String): Preferences.Key<Boolean> = booleanPreferencesKey("en_$id")
    private fun modeKey(id: String): Preferences.Key<String> = stringPreferencesKey("mode_$id")
}
