package vegabobo.languageselector.service

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import vegabobo.languageselector.IUserService
import vegabobo.languageselector.ui.screen.main.OperationMode

object UserServiceProvider {

    private val tag = this.javaClass.simpleName

    var connection = Connection()
    var opMode = OperationMode.NONE

    suspend fun getServiceOrNull(): IUserService? {
        return withTimeoutOrNull(20_000) {
            connection.binder.filterNotNull().first { it.asBinder().isBinderAlive }
        }
    }

    fun run(
        onFail: () -> Unit = {},
        onConnected: suspend IUserService.() -> Unit,
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            val service = getServiceOrNull()
            if (service == null) {
                Log.w(tag, "Service unavailable.")
                onFail()
                return@launch
            }
            try {
                opMode = if (service.uid == 0) OperationMode.ROOT else OperationMode.SHIZUKU
                onConnected(service)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(tag, "Language service operation failed", e)
                onFail()
            }
        }
    }

    fun isConnected(): Boolean {
        return connection.SERVICE?.asBinder()?.isBinderAlive == true
    }
}
