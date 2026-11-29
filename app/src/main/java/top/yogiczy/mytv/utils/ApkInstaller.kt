package top.yogiczy.mytv.utils

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ApkInstallState {
    data object Idle : ApkInstallState
    data object Preparing : ApkInstallState
    data class Confirmation(val sessionId: Int, val intent: Intent) : ApkInstallState
    data class Legacy(val intent: Intent) : ApkInstallState
    data class Failed(val message: String) : ApkInstallState
    data object Cancelled : ApkInstallState
    data object Installing : ApkInstallState
}

object ApkInstaller : Loggable() {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val INSTALL_STATUS_ACTION = "top.yogiczy.mytv.action.INSTALL_STATUS"
    private val mutableState = MutableStateFlow<ApkInstallState>(ApkInstallState.Idle)
    val state = mutableState.asStateFlow()
    private var activeSessionId: Int? = null

    suspend fun install(context: Context, file: File) {
        if (!mutableState.compareAndSet(ApkInstallState.Idle, ApkInstallState.Preparing)) return
        val appContext = context.applicationContext
        try {
            withContext(Dispatchers.IO) {
                val error = validationError(appContext, file)
                if (error != null) {
                    mutableState.value = ApkInstallState.Failed(error)
                    return@withContext
                }
                try {
                    submitSession(appContext, file)
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    log.w("无法提交安装会话，尝试打开系统安装器", ex)
                    mutableState.value = ApkInstallState.Legacy(legacyIntent(appContext, file))
                }
            }
        } catch (ex: CancellationException) {
            mutableState.compareAndSet(ApkInstallState.Preparing, ApkInstallState.Idle)
            throw ex
        } catch (ex: Exception) {
            log.e("无法准备安装更新", ex)
            mutableState.value = ApkInstallState.Failed("无法准备安装更新，请重新下载后重试")
        }
    }

    @Suppress("DEPRECATION")
    fun validationError(context: Context, file: File): String? {
        if (!file.isFile || file.length() == 0L) return "更新包文件为空或已丢失，请重新下载"
        val packageManager = context.packageManager
        val signingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val candidate = packageManager.getPackageArchiveInfo(file.path, signingFlags)
            ?: return "无法解析更新包，请重新下载"
        if (candidate.packageName != context.packageName) return "更新包属于其他应用"
        val installed = packageManager.getPackageInfo(context.packageName, signingFlags)
        if (PackageInfoCompat.getLongVersionCode(candidate) <= PackageInfoCompat.getLongVersionCode(installed)) {
            return "更新包的版本不高于当前版本"
        }
        val candidateSigners = signers(candidate)
        if (candidateSigners.isEmpty() || candidateSigners != signers(installed)) {
            return "更新包与当前应用签名不一致，无法覆盖安装"
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<Signature> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners.orEmpty().toSet()
        } else {
            info.signatures.orEmpty().toSet()
        }
    }

    private suspend fun submitSession(context: Context, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(file.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        var committed = false
        var statusCallback: PendingIntent? = null
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                    session.fsync(out)
                }
                currentCoroutineContext().ensureActive()

                val statusIntent = Intent(context, ApkInstallStatusReceiver::class.java).apply {
                    action = INSTALL_STATUS_ACTION
                    putExtra(PackageInstaller.EXTRA_SESSION_ID, sessionId)
                }
                val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
                val callback = PendingIntent.getBroadcast(
                    context, sessionId, statusIntent, PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag,
                )
                statusCallback = callback
                synchronized(this) {
                    activeSessionId = sessionId
                    mutableState.value = ApkInstallState.Installing
                }
                session.commit(callback.intentSender)
                committed = true
                log.d("已提交系统安装会话: $sessionId")
            }
        } catch (ex: Exception) {
            if (!committed) throw ex
            log.w("已提交安装会话，关闭会话句柄失败: $sessionId", ex)
        } finally {
            if (!committed) {
                abandonSession(context, sessionId)
                runCatching { statusCallback?.cancel() }
                    .onFailure { log.w("无法清理安装会话回调: $sessionId", it) }
                synchronized(this) {
                    if (activeSessionId == sessionId) {
                        activeSessionId = null
                        mutableState.value = ApkInstallState.Preparing
                    }
                }
            }
        }
    }

    @Synchronized
    internal fun onSessionStatus(context: Context, intent: Intent) {
        if (intent.action != INSTALL_STATUS_ACTION) return
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (sessionId < 0) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (activeSessionId == null &&
            mutableState.value == ApkInstallState.Idle &&
            status == PackageInstaller.STATUS_PENDING_USER_ACTION
        ) {
            activeSessionId = sessionId
        }
        if (activeSessionId != sessionId) return
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        log.d("系统安装会话 $sessionId 状态: $status ${message.orEmpty()}")
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmation = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
            if (confirmation == null) {
                activeSessionId = null
                mutableState.value = ApkInstallState.Failed("系统未提供安装确认界面")
                abandonSession(context, sessionId)
            } else {
                mutableState.value = ApkInstallState.Confirmation(sessionId, confirmation)
            }
            return
        }

        activeSessionId = null
        mutableState.value = when (status) {
            PackageInstaller.STATUS_SUCCESS -> ApkInstallState.Idle
            PackageInstaller.STATUS_FAILURE_ABORTED -> ApkInstallState.Cancelled
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                ApkInstallState.Failed("系统阻止了安装，请检查此应用的安装未知应用权限")
            PackageInstaller.STATUS_FAILURE_CONFLICT ->
                ApkInstallState.Failed("更新包与已安装的应用冲突，请检查应用版本和签名")
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                ApkInstallState.Failed("更新包与此设备不兼容")
            PackageInstaller.STATUS_FAILURE_INVALID ->
                ApkInstallState.Failed("更新包无效，请重新下载")
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                ApkInstallState.Failed("设备存储空间不足，无法安装更新")
            else -> ApkInstallState.Failed("系统安装更新失败，请重试")
        }
    }

    fun consumeAction(current: ApkInstallState): Boolean = when (current) {
        is ApkInstallState.Confirmation -> mutableState.compareAndSet(current, ApkInstallState.Installing)
        is ApkInstallState.Legacy, is ApkInstallState.Failed, ApkInstallState.Cancelled ->
            mutableState.compareAndSet(current, ApkInstallState.Idle)
        else -> false
    }

    fun actionLaunchFailed(context: Context, current: ApkInstallState, error: Exception) {
        log.e("无法打开系统安装确认界面", error)
        val failure = ApkInstallState.Failed("无法打开系统安装器，请检查系统限制或手动安装")
        if (current is ApkInstallState.Confirmation) {
            synchronized(this) {
                if (activeSessionId != current.sessionId) return
                activeSessionId = null
                mutableState.value = failure
            }
            abandonSession(context, current.sessionId)
        } else if (current is ApkInstallState.Legacy) {
            mutableState.compareAndSet(ApkInstallState.Idle, failure)
        }
    }

    private fun abandonSession(context: Context, sessionId: Int) {
        runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
            .onFailure { log.w("无法清理安装会话 $sessionId", it) }
    }

    // The LAN upload entry point also opens the system installer for non-update APKs.
    fun installApk(context: Context, filePath: String): Boolean {
        return try {
            context.startActivity(legacyIntent(context, File(filePath)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (ex: Exception) {
            log.e("无法打开上传 APK 的系统安装器", ex)
            false
        }
    }

    @SuppressLint("SetWorldReadable")
    private fun legacyIntent(context: Context, file: File): Intent {
        require(file.isFile) { "APK file is missing" }
        val cacheFile = File(context.cacheDir, file.name)
        if (cacheFile.canonicalFile != file.canonicalFile) {
            file.copyTo(cacheFile, overwrite = true)
        }
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", cacheFile)
        } else {
            cacheFile.setReadable(true, false)
            Uri.fromFile(cacheFile)
        }
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                clipData = ClipData.newRawUri(cacheFile.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}

class ApkInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ApkInstaller.onSessionStatus(context, intent)
    }
}
