package vegabobo.languageselector

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        com.topjohnwu.superuser.Shell.enableVerboseLogging = BuildConfig.DEBUG
        com.topjohnwu.superuser.Shell.setDefaultBuilder(com.topjohnwu.superuser.Shell.Builder.create().setTimeout(10))
    }
}
