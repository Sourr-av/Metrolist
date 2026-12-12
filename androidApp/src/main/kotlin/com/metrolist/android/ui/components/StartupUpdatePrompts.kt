@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.android.App
import com.metrolist.android.BuildConfig
import com.metrolist.android.ui.screens.settings.ReleaseNotesSheet
import com.metrolist.android.update.AppUpdateManager
import com.metrolist.android.update.AppUpdateState
import com.metrolist.android.update.GitHubRelease
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_not_now
import com.metrolist.shared.generated.resources.updates_action
import com.metrolist.shared.generated.resources.updates_available_message
import com.metrolist.shared.generated.resources.updates_available_title
import com.metrolist.shared.generated.resources.updates_changelog_preview
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.AlertDialog
import com.metrolist.shared.ui.components.PopupContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.hours

private data class StartupUpdatePrompt(val release: GitHubRelease, val changelog: String)

@Stable
internal class StartupUpdatePresentation {
    var installedReleaseNotes by mutableStateOf<GitHubRelease?>(null)
}

/** Keep dialog-only state reads out of the app root. */
@Composable
internal fun StartupUpdatePrompts(presentation: StartupUpdatePresentation, onOpenUpdateDetails: () -> Unit) {
    val context = LocalContext.current
    if (!BuildConfig.UPDATER_ENABLED) {
        LaunchedEffect(Unit) {
            AppUpdateManager.clearDisabledUpdaterNotices(context)
            presentation.installedReleaseNotes = null
            Settings.shared.lastRunAppVersion = BuildConfig.VERSION_NAME
        }
        return
    }
    var updatePrompt by remember { mutableStateOf<StartupUpdatePrompt?>(null) }
    val updateScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (!App.claimStartupUpdateCheck()) return@LaunchedEffect
        val previousVersion = Settings.shared.lastRunAppVersion
        val wasUpdated = previousVersion.isNotBlank() && previousVersion != BuildConfig.VERSION_NAME
        val available =
            AppUpdateManager.checkAtStartup(
                context = context,
                networkEnabled = Settings.shared.checkForUpdates,
            )
        if (available == null) {
            Settings.shared.updatePromptVersion = ""
            Settings.shared.launchesSinceUpdatePrompt = 0
        } else if (Settings.shared.updatePromptVersion != available.updateKey) {
            Settings.shared.updatePromptVersion = available.updateKey
            Settings.shared.launchesSinceUpdatePrompt = 0
            updatePrompt = withContext(Dispatchers.Default) {
                StartupUpdatePrompt(available, available.changelogSnippet())
            }
        } else {
            val launches = Settings.shared.launchesSinceUpdatePrompt + 1
            if (launches >= 2) {
                updatePrompt = withContext(Dispatchers.Default) {
                    StartupUpdatePrompt(available, available.changelogSnippet())
                }
                Settings.shared.launchesSinceUpdatePrompt = 0
            } else {
                Settings.shared.launchesSinceUpdatePrompt = launches
            }
        }
        if (wasUpdated) {
            presentation.installedReleaseNotes =
                withContext(Dispatchers.IO) {
                    AppUpdateManager.pendingReleaseForInstalledVersion()
                        ?: AppUpdateManager.releaseForInstalledVersion()
                }
        }
        if (!BuildConfig.UPDATER_ENABLED || !wasUpdated || presentation.installedReleaseNotes != null ||
            AppUpdateManager.releases.value.isNotEmpty()
        ) {
            Settings.shared.lastRunAppVersion = BuildConfig.VERSION_NAME
        }
    }

    LaunchedEffect(Unit) {
        // Hourly keeps nightly users current while staying far below GitHub's unauthenticated rate limit.
        while (true) {
            delay(1.hours)
            if (Settings.shared.checkForUpdates) AppUpdateManager.checkAtStartup(context, networkEnabled = true)
        }
    }

    PopupContent(updatePrompt) { prompt ->
        val release = prompt.release
        AlertDialog(
            onDismissRequest = { updatePrompt = null },
            title = { Text(stringResource(Res.string.updates_available_title, release.version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.updates_available_message))
                    Text(
                        text = stringResource(Res.string.updates_changelog_preview),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = prompt.changelog,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 7,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        updatePrompt = null
                        onOpenUpdateDetails()
                        updateScope.launch { AppUpdateManager.download(context, release) }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.updates_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { updatePrompt = null }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.action_not_now))
                }
            },
        )
    }
}

/** Retain the release sheet's original navigation/platform composition locals. */
@Composable
internal fun StartupInstalledReleaseNotes(presentation: StartupUpdatePresentation) {
    if (!BuildConfig.UPDATER_ENABLED) return
    presentation.installedReleaseNotes?.let { release ->
        ReleaseNotesSheet(
            release = release,
            onDismiss = {
                presentation.installedReleaseNotes = null
                AppUpdateManager.clearPendingRelease()
            },
        )
    }
}

private fun GitHubRelease.changelogSnippet(): String {
    val lines =
        body
            .orEmpty()
            .lineSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toList()
    val versionHeading =
        lines.indexOfFirst { line ->
            line.trimStart('#', ' ').startsWith("Version $version", ignoreCase = true)
        }
    val firstChangesHeading =
        lines.indexOfFirst { line ->
            line.startsWith('#') && !line.contains("maintenance mode", ignoreCase = true)
        }
    val startIndex =
        when {
            versionHeading >= 0 -> versionHeading + 1
            firstChangesHeading >= 0 -> firstChangesHeading
            else -> 0
        }
    return lines
        .subList(startIndex, lines.size)
        .take(15)
        .joinToString("\n")
}

internal val AppUpdateState.hasPendingUpdate: Boolean
    get() = BuildConfig.UPDATER_ENABLED && when (this) {
        is AppUpdateState.Available, is AppUpdateState.Downloading, is AppUpdateState.Downloaded -> true
        is AppUpdateState.Error -> release != null
        else -> false
    }
