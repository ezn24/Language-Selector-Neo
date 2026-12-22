package vegabobo.languageselector

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ipc.RootService
import dagger.hilt.android.AndroidEntryPoint
import rikka.shizuku.Shizuku
import vegabobo.languageselector.service.RootUserService
import vegabobo.languageselector.service.UserService
import vegabobo.languageselector.service.UserServiceProvider
import vegabobo.languageselector.ui.screen.Navigation
import vegabobo.languageselector.ui.screen.main.OperationMode
import vegabobo.languageselector.ui.theme.LanguageSelector
import vegabobo.languageselector.ui.theme.Appearance
import vegabobo.languageselector.ui.theme.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*

object ShizukuArgs {
    val userServiceArgs =
        Shizuku.UserServiceArgs(
            ComponentName(BuildConfig.APPLICATION_ID, UserService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
}


@AndroidEntryPoint
class MainActivity : ComponentActivity(), Shizuku.OnRequestPermissionResultListener {

    private val binderReceived = Shizuku.OnBinderReceivedListener {
        if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
            requestShizukuPermissionIfNeeded()
        }
    }

    val acRequestCode = 1
    private var hasRequestedShizukuPermission = false

    fun bindShizuku() {
        Shizuku.bindUserService(ShizukuArgs.userServiceArgs, UserServiceProvider.connection)
    }

    private val REQUEST_PERMISSION_RESULT_LISTENER = this::onRequestPermissionResult

    override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
        if (requestCode == acRequestCode && grantResult == PackageManager.PERMISSION_GRANTED)
            bindShizuku()
    }

    private fun requestShizukuPermissionIfNeeded() {
        if (!Shizuku.pingBinder()) {
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            if (!UserServiceProvider.isConnected()) bindShizuku()
            return
        }
        if (hasRequestedShizukuPermission || Shizuku.shouldShowRequestPermissionRationale()) {
            return
        }
        hasRequestedShizukuPermission = true
        Shizuku.requestPermission(acRequestCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasRequestedShizukuPermission =
            savedInstanceState?.getBoolean(STATE_SHIZUKU_PERMISSION_REQUESTED) ?: false
        Shizuku.addRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER)
        Shizuku.addBinderReceivedListener(binderReceived)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.isNavigationBarContrastEnforced = false
        setContent {
            val prefs = remember { getSharedPreferences("appearance", MODE_PRIVATE) }
            var appearance by remember {
                mutableStateOf(Appearance(ThemeMode.fromPreference(prefs.getString("mode", null)), prefs.getBoolean("pure_black", false)))
            }
            LanguageSelector(darkTheme = appearance.mode.isDark(isSystemInDarkTheme()), pureBlack = appearance.pureBlack) {
                Navigation(appearance) { updated ->
                    appearance = updated
                    prefs.edit().putString("mode", updated.mode.name).putBoolean("pure_black", updated.pureBlack).apply()
                }
            }
        }

        RootReceivedListener.setListener(object : IRootListener {
            override fun onRootReceived() {
                val intent = Intent(application, RootUserService::class.java)
                RootService.bind(intent, UserServiceProvider.connection)
            }
        })
    }

    override fun onPostResume() {
        super.onPostResume()
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                requestShizukuPermissionIfNeeded()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_SHIZUKU_PERMISSION_REQUESTED, hasRequestedShizukuPermission)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER)
        RootReceivedListener.destroy()
        if (UserServiceProvider.isConnected()) {
            when (UserServiceProvider.opMode) {
                OperationMode.ROOT -> RootService.unbind(UserServiceProvider.connection)
                OperationMode.SHIZUKU -> runCatching { Shizuku.unbindUserService(
                    ShizukuArgs.userServiceArgs,
                    UserServiceProvider.connection,
                    true
                ) }

                else -> Log.d(BuildConfig.APPLICATION_ID, "UserService not bound.")
            }
        }
        super.onDestroy()
    }

    companion object {
        private const val STATE_SHIZUKU_PERMISSION_REQUESTED =
            "shizuku_permission_requested"
    }

}
