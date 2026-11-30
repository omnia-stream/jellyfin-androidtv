/*
 * Omnia additions to jellyfin-androidtv.
 * Copyright (C) 2026 Omnia Stream, LLC
 * GPL-2.0-or-later. See the LICENSE file at the root of this repository.
 */
package com.omniastream.tv

import android.content.ClipData
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.androidtv.BuildConfig
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.auth.repository.ServerRepository
import org.jellyfin.androidtv.auth.repository.SessionRepository
import org.jellyfin.androidtv.auth.store.AuthenticationPreferences
import org.jellyfin.androidtv.data.service.BackgroundService
import org.jellyfin.androidtv.ui.base.Icon
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.base.list.ListButton
import org.jellyfin.androidtv.ui.navigation.ActivityDestinations
import org.jellyfin.androidtv.ui.navigation.focus.focusKey
import org.jellyfin.androidtv.ui.playback.MediaManager
import org.jellyfin.androidtv.ui.settings.util.copyAction
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.koin.compose.koinInject
import timber.log.Timber

/** Public source of this app (GPL-2.0 requires offering it). The repository is to be created before release. */
const val OMNIA_TV_SOURCE_URL = "https://github.com/omnia-stream/jellyfin-androidtv"

/**
 * "Sign out of Omnia" for the settings menu (D-048). One press signs the TV out completely, so the next person sees the
 * Omnia sign-in screen and nothing of this member's library:
 * 1. ends the session on the member's server (it disappears from their server's device list),
 * 2. forgets the server and its saved sign-in on this TV,
 * 3. revokes this TV's Omnia device token, and
 * 4. restarts at the startup screen, which shows the Omnia code sign-in again.
 * Each step is best effort: offline, the server-side session and token still expire on their own.
 */
fun LazyListScope.omniaSignOutItem() = item {
	val activity = LocalActivity.current
	val lifecycleScope = LocalLifecycleOwner.current.lifecycleScope
	val api = koinInject<ApiClient>()
	val sessionRepository = koinInject<SessionRepository>()
	val serverRepository = koinInject<ServerRepository>()
	val authenticationPreferences = koinInject<AuthenticationPreferences>()
	val mediaManager = koinInject<MediaManager>()
	val backgroundService = koinInject<BackgroundService>()
	var busy by remember { mutableStateOf(false) }

	ListButton(
		leadingContent = { Icon(painterResource(R.drawable.ic_logout), contentDescription = null) },
		headingContent = { Text(stringResource(R.string.omnia_sign_out_tv)) },
		captionContent = { Text(stringResource(R.string.omnia_sign_out_tv_caption)) },
		enabled = !busy,
		onClick = {
			if (busy) return@ListButton
			busy = true
			val context = activity?.applicationContext ?: return@ListButton
			lifecycleScope.launch {
				val serverId = sessionRepository.currentSession.value?.serverId
				try {
					withContext(Dispatchers.IO) { api.sessionApi.reportSessionEnded() }
				} catch (e: CancellationException) {
					throw e
				} catch (e: Exception) {
					Timber.w(e, "Omnia sign-out: couldn't end the server session")
				}
				mediaManager.clearAudioQueue()
				backgroundService.clearBackgrounds()
				sessionRepository.destroyCurrentSession()
				if (serverId != null) serverRepository.deleteServer(serverId)
				authenticationPreferences[AuthenticationPreferences.lastServerId] = ""
				authenticationPreferences[AuthenticationPreferences.lastUserId] = ""
				OmniaTv.signOut(context)

				activity.startActivity(ActivityDestinations.startup(activity))
				activity.finishAfterTransition()
			}
		},
		modifier = Modifier.focusKey("omnia_sign_out"),
	)
}

/** The Omnia lines at the top of Settings > About: app version, what it is built on, and where its source is. */
fun LazyListScope.omniaAboutItems() {
	item {
		val heading = stringResource(R.string.omnia_about_version_tv)
		val caption = "Omnia ${BuildConfig.VERSION_NAME} ${BuildConfig.BUILD_TYPE}"
		ListButton(
			leadingContent = { Icon(painterResource(R.drawable.ic_jellyfin), contentDescription = null) },
			headingContent = { Text(heading) },
			captionContent = { Text(caption) },
			onClick = copyAction(ClipData.newPlainText(heading, caption)),
			modifier = Modifier.focusKey("omnia_version"),
		)
	}

	item {
		val heading = stringResource(R.string.omnia_about_source_tv)
		val caption = stringResource(R.string.omnia_about_source_tv_caption, OMNIA_TV_SOURCE_URL.substringAfter("://"))
		ListButton(
			leadingContent = { Icon(painterResource(R.drawable.ic_guide), contentDescription = null) },
			headingContent = { Text(heading) },
			captionContent = { Text(caption) },
			onClick = copyAction(ClipData.newPlainText(heading, OMNIA_TV_SOURCE_URL)),
			modifier = Modifier.focusKey("omnia_source"),
		)
	}
}
