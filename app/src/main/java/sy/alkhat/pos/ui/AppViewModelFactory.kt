package sy.alkhat.pos.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import sy.alkhat.pos.AppContainer
import sy.alkhat.pos.ui.balance.BalanceViewModel
import sy.alkhat.pos.ui.commission.CommissionViewModel
import sy.alkhat.pos.ui.home.HomeViewModel
import sy.alkhat.pos.ui.log.LogViewModel
import sy.alkhat.pos.ui.operation.OperationViewModel
import sy.alkhat.pos.ui.settings.SettingsViewModel
import sy.alkhat.pos.ui.welcome.WelcomeViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(WelcomeViewModel::class.java) ->
                WelcomeViewModel(container.settings) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.db, container.settings) as T
            modelClass.isAssignableFrom(OperationViewModel::class.java) ->
                OperationViewModel(container.db, container.settings, container.sims, container.ussd, container.secrets) as T
            modelClass.isAssignableFrom(BalanceViewModel::class.java) ->
                BalanceViewModel(container.settings, container.sims, container.ussd, container.secrets) as T
            modelClass.isAssignableFrom(LogViewModel::class.java) ->
                LogViewModel(container.db) as T
            modelClass.isAssignableFrom(CommissionViewModel::class.java) ->
                CommissionViewModel(container.db, container.settings, container.sims, container.ussd, container.secrets) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container.settings, container.sims, container.secrets) as T
            else -> throw IllegalArgumentException("Unknown VM ${modelClass.name}")
        }
    }
}
