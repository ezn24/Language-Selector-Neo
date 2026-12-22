package vegabobo.languageselector.service

import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow
import vegabobo.languageselector.IUserService

class Connection : ServiceConnection {
    val binder = MutableStateFlow<IUserService?>(null)

    @Volatile
    var SERVICE: IUserService? = null
    fun set(service: IUserService?) {
        SERVICE = service
        binder.value = service
    }

    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
        set(IUserService.Stub.asInterface(service))
    }

    override fun onServiceDisconnected(name: ComponentName?) {
        set(null)
    }
}
