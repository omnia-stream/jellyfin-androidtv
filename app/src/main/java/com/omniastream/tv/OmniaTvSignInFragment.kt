/*
 * Omnia additions to jellyfin-androidtv.
 * Copyright (C) 2026 Omnia Stream, LLC
 * GPL-2.0-or-later. See the LICENSE file at the root of this repository.
 */
package com.omniastream.tv

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.add
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import androidx.fragment.compose.content
import org.jellyfin.androidtv.ui.startup.fragment.SelectServerFragment
import org.jellyfin.androidtv.ui.startup.fragment.StartupToolbarFragment
import com.omniastream.auth.OmniaSignIn
import com.omniastream.auth.OmniaSignIn.Reason
import com.omniastream.auth.OmniaSignIn.State
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.auth.repository.AuthenticationRepository
import org.jellyfin.androidtv.auth.repository.ServerRepository
import org.jellyfin.androidtv.ui.background.AppBackground
import org.jellyfin.androidtv.ui.base.CircularProgressIndicator
import org.jellyfin.androidtv.ui.base.JellyfinTheme
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.base.button.Button
import org.jellyfin.sdk.Jellyfin
import org.koin.compose.koinInject

private val Cream = Color(0xFFF6F0E2)
private val CreamSoft = Color(0xFFEDE4CF)
private val Ink = Color(0xFF241B15)

/**
 * Omnia's TV sign-in screen (D-048): a short code on screen, approved on the member's phone or computer. Shown at
 * startup when there's no signed-in session. Technical members can still add a server by address.
 */
class OmniaTvSignInFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?) = content {
        JellyfinTheme {
            val context = LocalContext.current
            val jellyfin = koinInject<Jellyfin>()
            val servers = koinInject<ServerRepository>()
            val auth = koinInject<AuthenticationRepository>()
            val signIn = remember { OmniaTv.signIn(context, jellyfin, servers, auth) }
            AppBackground()
            val scope = rememberCoroutineScope()
            OmniaTvSignInScreen(
                signIn,
                OmniaTv.linkHost,
                onConnectByAddress = ::showServerSelection,
                // Signed in to Omnia but no server on this TV: nothing to end on a server, so revoke and forget the token.
                onSignOut = {
                    scope.launch {
                        OmniaTv.signOut(context.applicationContext)
                        signIn.reset()
                    }
                },
            )
        }
    }

    /** Upstream's server list and "add server by address", for technical members (same as StartupActivity). */
    private fun showServerSelection() = parentFragmentManager.commit {
        replace<StartupToolbarFragment>(R.id.content_view)
        add<SelectServerFragment>(R.id.content_view)
    }
}

@Composable
fun OmniaTvSignInScreen(signIn: OmniaSignIn, linkHost: String, onConnectByAddress: () -> Unit, onSignOut: () -> Unit) {
    val state by signIn.state.collectAsState()

    // Still signed in to Omnia (no server yet, or the app restarted): pick that up instead of offering "Sign in" again.
    LaunchedEffect(Unit) { signIn.resume() }

    LaunchedEffect(state) {
        // The TV app's own session observer opens the home screen; here we only reset for next time.
        if (state is State.Done) signIn.reset()
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.padding(horizontal = 64.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(64.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.width(240.dp),
            )
            // Scrolls on short screens; moving focus with the remote brings the focused button into view.
            Column(Modifier.widthIn(max = 680.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.Start) {
                when (val s = state) {
                    State.Idle -> Idle(signIn::start, onConnectByAddress)
                    State.Starting -> Busy(stringResource(R.string.omnia_starting))
                    is State.ShowCode -> ShowCode(s.userCode, linkHost, signIn::reset)
                    State.ConnectingServer, is State.Done -> Busy(stringResource(R.string.omnia_connecting_server))
                    // Signed in to Omnia without a usable server: the only place on the TV to sign out (Settings needs a server).
                    State.NoServer -> Problem(stringResource(R.string.omnia_no_server), signIn::start, onSignOut)
                    is State.Failed -> Problem(
                        stringResource(reasonText(s.reason)),
                        signIn::start,
                        onSignOut.takeIf { s.reason == Reason.PAUSED },
                    )
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, color = Color.White, fontSize = 30.sp, fontFamily = OmniaTvFonts.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Cream, fontSize = 20.sp, lineHeight = 28.sp, fontFamily = OmniaTvFonts.Serif, modifier = modifier)
}

@Composable
private fun Action(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier) {
        Text(text.uppercase(), fontFamily = OmniaTvFonts.Mono, letterSpacing = 1.5.sp, fontSize = 16.sp)
    }
}

@Composable
private fun Idle(onStart: () -> Unit, onConnectByAddress: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Heading(stringResource(R.string.omnia_welcome_tv))
    Spacer(Modifier.height(16.dp))
    Body(stringResource(R.string.omnia_tagline))
    Spacer(Modifier.height(32.dp))
    Action(stringResource(R.string.omnia_sign_in), onStart, Modifier.focusRequester(focus))
    Spacer(Modifier.height(16.dp))
    Action(stringResource(R.string.omnia_connect_by_address), onConnectByAddress)
}

@Composable
private fun ShowCode(code: String, linkHost: String, onCancel: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Heading(stringResource(R.string.omnia_code_heading_tv, linkHost))
    Spacer(Modifier.height(16.dp))
    Text(
        code,
        color = Ink,
        fontSize = 48.sp,
        letterSpacing = 8.sp,
        fontFamily = OmniaTvFonts.Mono,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Cream)
            .padding(horizontal = 28.dp, vertical = 10.dp)
            .semantics { contentDescription = code.toList().joinToString(" ") },
    )
    Spacer(Modifier.height(24.dp))
    Body(stringResource(R.string.omnia_code_help_tv))
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.omnia_waiting),
        color = CreamSoft,
        fontSize = 18.sp,
        fontFamily = OmniaTvFonts.Serif,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Spacer(Modifier.height(24.dp))
    Action(stringResource(R.string.omnia_cancel), onCancel, Modifier.focusRequester(focus))
}

@Composable
private fun Busy(text: String) {
    CircularProgressIndicator(color = Color(0xFFC79A3D))
    Spacer(Modifier.height(20.dp))
    Body(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun Problem(text: String, onRetry: () -> Unit, onSignOut: (() -> Unit)? = null) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    var signingOut by remember { mutableStateOf(false) }
    Text(text, color = Cream, fontSize = 20.sp, lineHeight = 28.sp, fontFamily = OmniaTvFonts.Serif, textAlign = TextAlign.Start,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
    Spacer(Modifier.height(24.dp))
    Action(stringResource(R.string.omnia_try_again), onRetry, Modifier.focusRequester(focus))
    if (onSignOut != null) {
        Spacer(Modifier.height(16.dp))
        Action(stringResource(R.string.omnia_sign_out_tv), {
            if (!signingOut) {
                signingOut = true // one press is enough; the screen returns to the start when done
                onSignOut()
            }
        })
    }
}

private fun reasonText(reason: Reason) = when (reason) {
    Reason.CODE_EXPIRED -> R.string.omnia_error_code_expired
    Reason.OFFLINE -> R.string.omnia_error_offline
    Reason.PAUSED -> R.string.omnia_error_paused
    Reason.SERVER_UNREACHABLE -> R.string.omnia_error_server
    Reason.TIMED_OUT -> R.string.omnia_error_timed_out
    Reason.UNKNOWN -> R.string.omnia_error_unknown
}
