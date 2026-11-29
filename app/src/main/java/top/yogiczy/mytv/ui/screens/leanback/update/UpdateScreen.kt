package top.yogiczy.mytv.ui.screens.leanback.update

import android.content.Context
import android.content.pm.PackageInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.withResumed
import kotlinx.coroutines.delay
import top.yogiczy.mytv.AppGlobal
import top.yogiczy.mytv.ui.screens.leanback.settings.LeanbackSettingsViewModel
import top.yogiczy.mytv.ui.screens.leanback.toast.LeanbackToastState
import top.yogiczy.mytv.ui.screens.leanback.update.components.LeanbackUpdateDialog
import top.yogiczy.mytv.utils.ApkInstallState
import top.yogiczy.mytv.utils.ApkInstaller
import java.io.File

@Composable
fun LeanbackUpdateScreen(
    modifier: Modifier = Modifier,
    settingsViewModel: LeanbackSettingsViewModel = viewModel(),
    updateViewModel: LeanBackUpdateViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val packageInfo = rememberPackageInfo()
    val latestFile = remember { File(AppGlobal.cacheDir, "latest.apk") }
    val installState by ApkInstaller.state.collectAsState()

    LaunchedEffect(Unit) {
        // 延迟到启动稳定后再检测，避免与启动期的直播源/EPG 加载争抢网络和 CPU
        delay(30_000)
        updateViewModel.checkUpdate(packageInfo.versionName)

        val latestRelease = updateViewModel.latestRelease
        if (
            updateViewModel.isUpdateAvailable &&
            latestRelease.version != settingsViewModel.appLastLatestVersion
        ) {
            settingsViewModel.appLastLatestVersion = latestRelease.version

            if (settingsViewModel.updateForceRemind) {
                updateViewModel.showDialog = true
            } else {
                LeanbackToastState.I.showToast("新版本: v${latestRelease.version}")
            }
        }
    }

    LaunchedEffect(installState, lifecycle) {
        val state = installState
        val intent = when (state) {
            is ApkInstallState.Confirmation -> state.intent
            is ApkInstallState.Legacy -> state.intent
            else -> null
        }
        if (intent != null) {
            lifecycle.withResumed {
                if (ApkInstaller.consumeAction(state)) {
                    try {
                        context.startActivity(intent)
                    } catch (error: Exception) {
                        ApkInstaller.actionLaunchFailed(context, state, error)
                    }
                }
            }
        } else if (state is ApkInstallState.Failed || state == ApkInstallState.Cancelled) {
            lifecycle.withResumed {
                if (ApkInstaller.consumeAction(state)) {
                    val message = if (state is ApkInstallState.Failed) state.message else "已取消安装，可重新尝试"
                    LeanbackToastState.I.showToast(message, id = "downloadProcess")
                }
            }
        }
    }

    LeanbackUpdateDialog(
        modifier = modifier,
        showDialogProvider = { updateViewModel.showDialog },
        onDismissRequest = { updateViewModel.showDialog = false },
        releaseProvider = { updateViewModel.latestRelease },
        onUpdateAndInstall = {
            updateViewModel.showDialog = false
            updateViewModel.downloadAndUpdate(context, latestFile)
        },
    )
}

@Composable
private fun rememberPackageInfo(context: Context = LocalContext.current): PackageInfo =
    context.packageManager.getPackageInfo(context.packageName, 0)
