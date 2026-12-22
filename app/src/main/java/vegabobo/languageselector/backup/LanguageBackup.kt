package vegabobo.languageselector.backup

import android.content.Context
import android.net.Uri
import android.os.LocaleList
import android.provider.DocumentsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import vegabobo.languageselector.IUserService
import java.util.Locale

object LanguageBackup {
    private const val FORMAT = "language-selector-neo"
    private const val MAX_BYTES = 1024 * 1024
    private val lock = Mutex()
    fun prefs(c: Context) = c.getSharedPreferences("locale_backup", Context.MODE_PRIVATE)

    private fun packages(c: Context) =
        c.packageManager.getInstalledApplications(0).map { it.packageName }.toSet()

    private suspend fun snapshot(c: Context, service: IUserService): ByteArray {
        val apps = JSONObject()
        val installed = packages(c)
        check(c.packageName in installed)
        for (pkg in installed.sorted()) {
            currentCoroutineContext().ensureActive()
            val locales = checkNotNull(service.getApplicationLocales(pkg))
            if (!locales.isEmpty) apps.put(pkg, locales.toLanguageTags())
        }
        return JSONObject().put("format", FORMAT).put("version", 1).put("apps", apps)
            .toString(2).toByteArray().also { require(it.size <= MAX_BYTES) }
    }

    private fun write(c: Context, uri: Uri, bytes: ByteArray) =
        checkNotNull(c.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }

    suspend fun export(c: Context, service: IUserService, uri: Uri) = withContext(Dispatchers.IO) {
        write(c, uri, snapshot(c, service))
    }

    data class Preview(val applicable: Map<String, LocaleList>, val skipped: Int)

    suspend fun preview(c: Context, uri: Uri): Preview = withContext(Dispatchers.IO) {
        val bytes = checkNotNull(c.contentResolver.openInputStream(uri)).use { it.readNBytes(MAX_BYTES + 1) }
        require(bytes.size <= MAX_BYTES)
        val root = JSONObject(bytes.toString(Charsets.UTF_8))
        require(root.getString("format") == FORMAT && root.getInt("version") == 1)
        val apps = root.getJSONObject("apps")
        val installed = packages(c)
        val applicable = mutableMapOf<String, LocaleList>()
        for (pkg in apps.keys()) {
            val tags = apps.get(pkg) as String
            require(tags.isNotBlank())
            tags.split(',').forEach { Locale.Builder().setLanguageTag(it).build() }
            if (pkg in installed) applicable[pkg] = LocaleList.forLanguageTags(tags)
        }
        Preview(applicable, apps.length() - applicable.size)
    }

    suspend fun restore(service: IUserService, plan: Preview, applied: () -> Unit) = withContext(Dispatchers.IO) {
        for ((pkg, locales) in plan.applicable) {
            currentCoroutineContext().ensureActive()
            service.setApplicationLocales(pkg, locales)
            applied()
        }
    }

    suspend fun autoIfDue(c: Context, service: IUserService) = withContext(Dispatchers.IO) {
        lock.withLock {
            val prefs = prefs(c)
            val folder = prefs.getString("tree", null) ?: return@withLock
            val now = System.currentTimeMillis()
            if (now - prefs.getLong("last", 0) in 0 until 86_400_000L) return@withLock
            try {
                val bytes = snapshot(c, service)
                if (folder != prefs.getString("tree", null)) return@withLock
                val tree = Uri.parse(folder)
                val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                val uri = checkNotNull(DocumentsContract.createDocument(c.contentResolver, parent,
                    "application/json", "Language-Selector-Neo-$now.json"))
                try {
                    write(c, uri, bytes)
                } catch (e: Exception) {
                    runCatching { DocumentsContract.deleteDocument(c.contentResolver, uri) }
                    throw e
                }
                prefs.edit().putLong("last", now).remove("error").apply()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                prefs.edit().putString("error", e.localizedMessage ?: e.javaClass.simpleName).apply()
            }
        }
    }
}
