/*
 * Omnia additions to jellyfin-androidtv.
 * Copyright (C) 2026 Omnia Stream, LLC
 * GPL-2.0-or-later. See the LICENSE file at the root of this repository.
 */
package com.omniastream.tv

import android.content.Context
import android.os.Build
import com.omniastream.api.OmniaApi
import com.omniastream.auth.OmniaSignIn
import com.omniastream.auth.TokenStore
import kotlinx.coroutines.flow.first
import org.jellyfin.androidtv.BuildConfig
import org.jellyfin.androidtv.auth.model.AuthenticatedState
import org.jellyfin.androidtv.auth.model.AuthenticatingState
import org.jellyfin.androidtv.auth.model.ConnectedState
import org.jellyfin.androidtv.auth.model.ConnectingState
import org.jellyfin.androidtv.auth.model.QuickConnectAuthenticateMethod
import org.jellyfin.androidtv.auth.repository.AuthenticationRepository
import org.jellyfin.androidtv.auth.repository.ServerRepository
import org.jellyfin.sdk.Jellyfin
import timber.log.Timber
import java.io.IOException
import java.util.UUID

/**
 * Omnia sign-in for the TV app (D-048): the same device-code flow as the phone app. The member reads a short code on
 * the TV and approves it on their phone or computer at omniastream.com/link; Omnia then approves Quick Connect on the
 * member's own server, and the TV app's upstream login code stores the server and user as usual.
 */
object OmniaTv {
    /** omniastream.com in release builds; the Stage A website in debug builds (see app/build.gradle.kts). */
    val baseUrl: String get() = BuildConfig.OMNIA_URL

    /** What the member types on another device, e.g. "omniastream.com/link". */
    val linkHost: String get() = baseUrl.substringAfter("://").trimEnd('/') + "/link"

    @Volatile private var tokens: TokenStore? = null
    @Volatile private var signIn: OmniaSignIn? = null

    fun tokens(context: Context): TokenStore =
        tokens ?: synchronized(this) { tokens ?: TokenStore(context.applicationContext).also { tokens = it } }

    fun api(context: Context): OmniaApi {
        val store = tokens(context)
        return OmniaApi(baseUrl) { store.token() }
    }

    fun signIn(
        context: Context,
        jellyfin: Jellyfin,
        serverRepository: ServerRepository,
        authenticationRepository: AuthenticationRepository,
    ): OmniaSignIn = signIn ?: synchronized(this) {
        signIn ?: OmniaSignIn(
            jellyfin = jellyfin,
            tokens = tokens(context),
            omnia = api(context),
            deviceName = deviceName(),
            finish = { address, secret -> finish(serverRepository, authenticationRepository, address, secret) },
        ).also { signIn = it }
    }

    /** Signs this app out of Omnia: revokes the device token at Omnia (best effort), then forgets it here. */
    suspend fun signOut(context: Context) {
        try {
            api(context).signOut()
        } catch (e: IOException) {
            // Offline: the token still lapses after 90 days unused, and the member can revoke it on the website.
        }
        tokens(context).clear()
    }

    /** Adds the member's server and signs in with the approved Quick Connect secret, using the TV app's own code. */
    private suspend fun finish(
        serverRepository: ServerRepository,
        authenticationRepository: AuthenticationRepository,
        address: String,
        secret: String,
    ): OmniaSignIn.Result {
        val added = serverRepository.addServer(address).first { it !is ConnectingState }
        val serverId = (added as? ConnectedState)?.id ?: throw IOException("can't reach the member's server")
        val server = serverRepository.getServer(serverId) ?: throw IOException("server not stored")
        val login = authenticationRepository.authenticate(server, QuickConnectAuthenticateMethod(secret))
            .first { it !is AuthenticatingState }
        if (login != AuthenticatedState) {
            Timber.w("Omnia TV sign-in: login ended in %s", login)
            throw IOException("login failed")
        }
        // The TV app now has an active session; its startup screen moves on by itself. The token stays in its store.
        return OmniaSignIn.Result(address, serverId.toString(), UUID(0, 0), accessToken = "")
    }

    private fun deviceName(): String {
        val model = Build.MODEL.orEmpty()
        val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        return (if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model").trim().ifEmpty { "Android TV" }
    }
}
