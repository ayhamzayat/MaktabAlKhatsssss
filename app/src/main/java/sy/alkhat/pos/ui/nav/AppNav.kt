package sy.alkhat.pos.ui.nav

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import sy.alkhat.pos.ui.AppViewModelFactory
import sy.alkhat.pos.ui.balance.BalanceScreen
import sy.alkhat.pos.ui.balance.BalanceViewModel
import sy.alkhat.pos.ui.commission.CommissionScreen
import sy.alkhat.pos.ui.commission.CommissionViewModel
import sy.alkhat.pos.ui.home.HomeScreen
import sy.alkhat.pos.ui.home.HomeViewModel
import sy.alkhat.pos.ui.log.LogScreen
import sy.alkhat.pos.ui.log.LogViewModel
import sy.alkhat.pos.ui.operation.OperationScreen
import sy.alkhat.pos.ui.operation.OperationViewModel
import sy.alkhat.pos.ui.settings.SettingsScreen
import sy.alkhat.pos.ui.settings.SettingsViewModel
import sy.alkhat.pos.ui.welcome.WelcomeScreen
import sy.alkhat.pos.ui.welcome.WelcomeViewModel

object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val OP = "op"
    const val LOG = "log"
    const val BAL = "bal"
    const val COMM = "comm"
    const val SET = "set"
}

@Composable
fun AppNav(factory: AppViewModelFactory, hasPhonePermission: Boolean) {
    val welcomeVm: WelcomeViewModel = viewModel(factory = factory)
    val accepted by welcomeVm.accepted.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    if (accepted == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val start = remember { if (accepted == true) Routes.HOME else Routes.WELCOME }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onAccept = {
                    welcomeVm.accept()
                    nav.navigate(Routes.HOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel(factory = factory)
            val ui by vm.ui.collectAsStateWithLifecycle()
            HomeScreen(
                demo = ui.first,
                due = ui.second,
                onNew = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CALL_PHONE,
                            Manifest.permission.READ_PHONE_STATE,
                        ),
                    )
                    nav.navigate(Routes.OP)
                },
                onBalance = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CALL_PHONE,
                            Manifest.permission.READ_PHONE_STATE,
                        ),
                    )
                    nav.navigate(Routes.BAL)
                },
                onLog = { nav.navigate(Routes.LOG) },
                onCommission = { nav.navigate(Routes.COMM) },
                onSettings = { nav.navigate(Routes.SET) },
            )
        }
        composable(Routes.OP) {
            val vm: OperationViewModel = viewModel(factory = factory)
            val pair by vm.state.collectAsStateWithLifecycle()
            val ui = pair.first
            val settings = pair.second
            OperationScreen(
                ui = ui,
                settings = settings,
                onPhone = vm::setPhone,
                onGoService = vm::goService,
                onService = vm::chooseService,
                onAmount = vm::setAmount,
                onPickCode = vm::pickCode,
                onConfirm = { settings?.let { vm.goConfirm(it) } },
                onBack = {
                    if (ui.step == sy.alkhat.pos.ui.operation.OpStep.NUMBER) {
                        vm.reset()
                        nav.popBackStack()
                    } else {
                        vm.back()
                    }
                },
                onExecute = { vm.execute(settings ?: return@OperationScreen, hasPhonePermission) },
                onMark = vm::markResult,
                onHome = {
                    vm.reset()
                    nav.popBackStack()
                },
                onPayCommission = {
                    vm.reset()
                    nav.navigate(Routes.COMM) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }
        composable(Routes.BAL) {
            val vm: BalanceViewModel = viewModel(factory = factory)
            val ui by vm.ui.collectAsStateWithLifecycle()
            val settings by vm.settings.collectAsStateWithLifecycle()
            BalanceScreen(
                ui = ui,
                demo = settings?.demoMode ?: true,
                onQuery = { vm.query(it, hasPhonePermission) },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.LOG) {
            val vm: LogViewModel = viewModel(factory = factory)
            val items by vm.operations.collectAsStateWithLifecycle()
            LogScreen(items = items, onBack = { nav.popBackStack() })
        }
        composable(Routes.COMM) {
            val vm: CommissionViewModel = viewModel(factory = factory)
            val pair by vm.state.collectAsStateWithLifecycle()
            val setVm: SettingsViewModel = viewModel(factory = factory)
            val setState by setVm.state.collectAsStateWithLifecycle()
            val appSettings = setState.first
            CommissionScreen(
                ui = pair.first,
                batches = pair.second,
                onSend = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CALL_PHONE,
                            Manifest.permission.READ_PHONE_STATE,
                        ),
                    )
                    vm.sendDue(
                        hasPermission = hasPhonePermission,
                        percent = appSettings?.commissionPercent ?: 2.0,
                        codes = appSettings?.codes.orEmpty(),
                        sySub = appSettings?.syriatelSubId ?: -1,
                        mtnSub = appSettings?.mtnSubId ?: -1,
                    )
                },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.SET) {
            val vm: SettingsViewModel = viewModel(factory = factory)
            LaunchedEffect(Unit) { vm.refresh() }
            val pair by vm.state.collectAsStateWithLifecycle()
            SettingsScreen(
                settings = pair.first,
                sims = if (pair.second.isEmpty()) vm.currentSims() else pair.second,
                onDemo = vm::setDemo,
                onAccount = vm::setAccount,
                onPercent = vm::setPercent,
                onSy = vm::setSySub,
                onMtn = vm::setMtnSub,
                onTemplate = vm::setTemplate,
                onEnabled = vm::setEnabled,
                hasSecret = vm::hasSecret,
                onSaveSecret = vm::saveSecret,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
