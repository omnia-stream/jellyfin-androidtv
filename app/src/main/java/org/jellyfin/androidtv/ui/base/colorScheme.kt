package org.jellyfin.androidtv.ui.base

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import org.jellyfin.design.Tokens

// Omnia (D-048): the website's colours (maroon background, cream text, gold focus). Upstream values in git history.
fun colorScheme(): ColorScheme = ColorScheme(
	background = Color(0xFF4E0608),
	onBackground = Color(0xFFF6F0E2),
	button = Color(0x33F6F0E2),
	onButton = Color(0xFFF6F0E2),
	buttonFocused = Color(0xFFC79A3D),
	onButtonFocused = Color(0xFF4E0608),
	buttonDisabled = Color(0x1AF6F0E2),
	onButtonDisabled = Color(0x80EDE4CF),
	buttonActive = Color(0x4DC79A3D),
	onButtonActive = Color(0xFFF6F0E2),
	input = Color(0x33F6F0E2),
	onInput = Color(0xFFF6F0E2),
	inputFocused = Color(0xFFF6F0E2),
	onInputFocused = Color(0xFF241B15),
	rangeControlBackground = Color(0xFF8A1416),
	rangeControlFill = Color(0xFFC79A3D),
	rangeControlKnob = Color(0xFFF6F0E2),
	seekbarBuffer = Color(0x80EDE4CF),
	recording = Tokens.Color.colorRed300,
	onRecording = Tokens.Color.colorRed25,
	badge = Color(0xFFC79A3D),
	onBadge = Color(0xFF4E0608),
	listHeader = Color(0xFFFFFFFF),
	listOverline = Color(0xFFEDE4CF),
	listHeadline = Color(0xFFF6F0E2),
	listCaption = Color(0xFFEDE4CF),
	listButton = Color.Transparent,
	listButtonFocused = Color(0xFF8A1416),
	surface = Color(0xFF5E0B0D),
	scrim = Tokens.Color.colorBlack.copy(alpha = 0.67f),
)

@Immutable
data class ColorScheme(
	val background: Color,
	val onBackground: Color,

	val button: Color,
	val onButton: Color,
	val buttonFocused: Color,
	val onButtonFocused: Color,
	val buttonDisabled: Color,
	val onButtonDisabled: Color,
	val buttonActive: Color,
	val onButtonActive: Color,

	val input: Color,
	val onInput: Color,
	val inputFocused: Color,
	val onInputFocused: Color,

	val rangeControlBackground: Color,
	val rangeControlFill: Color,
	val rangeControlKnob: Color,
	val seekbarBuffer: Color,

	val recording: Color,
	val onRecording: Color,

	val badge: Color,
	val onBadge: Color,

	val listHeader: Color,
	val listOverline: Color,
	val listHeadline: Color,
	val listCaption: Color,
	val listButton: Color,
	val listButtonFocused: Color,

	val surface: Color,
	val scrim: Color,
)

val LocalColorScheme = staticCompositionLocalOf { colorScheme() }
