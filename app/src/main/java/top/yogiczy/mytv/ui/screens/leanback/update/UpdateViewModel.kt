package top.yogiczy.mytv.ui.screens.leanback.update

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yogiczy.mytv.data.entities.GitRelease
import top.yogiczy.mytv.data.repositories.git.GitRepository
import top.yogiczy.mytv.data.utils.Constants
import top.yogiczy.mytv.ui.screens.leanback.toast.LeanbackToastProperty
import top.yogiczy.mytv.ui.screens.leanback.toast.LeanbackToastState
import top.yogiczy.mytv.utils.ApkInstallState
import top.yogiczy.mytv.utils.ApkInstaller
import top.yogiczy.mytv.utils.Downloader
import top.yogiczy.mytv.utils.Logger
import top.yogiczy.mytv.utils.compareVersion
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipFile

class LeanBackUpdateViewModel : ViewModel() {
    private val log = Logger.create(javaClass.simpleName)

    private var _isChecking = false
    val isChecking get() = _isChecking
    private var _isUpdating = false

    private var _isUpdateAvailable by mutableStateOf(false)
    val isUpdateAvailable get() = _isUpdateAvailable

    private var downloadedRelease: GitRelease? = null

    private var _latestRelease by mutableStateOf(GitRelease())
    val latestRelease get() = _latestRelease

    var showDialog by mutableStateOf(false)

    suspend fun checkUpdate(currentVersion: String): Boolean {
        if (_isChecking) return false
        if (_isUpdateAvailable) return true

        return try {
            _isChecking = true
            _latestRelease = GitRepository().latestRelease(Constants.GIT_RELEASE_LATEST_URL)
            _isUpdateAvailable = _latestRelease.version.compareVersion(currentVersion) > 0
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e("检查更新失败", e)
            false
        } finally {
            _isChecking = false
        }
    }

    fun downloadAndUpdate(context: Context, latestFile: File) {
        if (!_isUpdateAvailable) return
        if (_isUpdating || ApkInstaller.state.value != ApkInstallState.Idle) {
            LeanbackToastState.I.showToast("更新正在处理")
            return
        }
        val release = _latestRelease
        _isUpdating = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val cached = downloadedRelease == release && matchesRelease(latestFile, release)
                    if (!cached) downloadRelease(release, latestFile)
                }
                downloadedRelease = release
                ApkInstaller.install(context.applicationContext, latestFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e("准备更新失败", e)
                LeanbackToastState.I.showToast("更新包下载或校验失败，请重试", id = "downloadProcess")
            } finally {
                _isUpdating = false
            }
        }
    }

    private suspend fun downloadRelease(release: GitRelease, latestFile: File) {
        val stagedFile = File.createTempFile("viewx-update-", ".part", latestFile.parentFile)
        val urls = listOf(release.downloadUrl, release.downloadUrl.removePrefix(Constants.GITHUB_PROXY)).distinct()
        val progress: (Int) -> Unit = {
            LeanbackToastState.I.showToast(
                "正在下载更新：$it%",
                LeanbackToastProperty.Duration.Custom(10_000),
                "downloadProcess",
            )
        }
        LeanbackToastState.I.showToast("开始下载更新", id = "downloadProcess")

        try {
            for ((index, url) in urls.withIndex()) {
                try {
                    Downloader.downloadTo(url, stagedFile.path, progress)
                    if (!matchesRelease(stagedFile, release)) throw IOException("APK 校验失败")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (index == urls.lastIndex) throw e
                    log.w("更新代理下载或校验失败，改用 GitHub 直连", e)
                    continue
                }
                if (!stagedFile.renameTo(latestFile)) throw IOException("无法保存更新包")
                return
            }
        } finally {
            stagedFile.delete()
        }
    }

    private fun matchesRelease(file: File, release: GitRelease): Boolean = runCatching {
        if (!ZipFile(file).use { it.getEntry("AndroidManifest.xml") != null }) return@runCatching false
        val expectedHash = release.sha256 ?: return@runCatching true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val actualHash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        actualHash.equals(expectedHash, ignoreCase = true)
    }.getOrDefault(false)
}
