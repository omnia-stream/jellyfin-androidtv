/*
 * Omnia additions to jellyfin-androidtv.
 * Copyright (C) 2026 Omnia Stream, LLC
 * GPL-2.0-or-later. See the LICENSE file at the root of this repository.
 */
package com.omniastream.tv

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.jellyfin.androidtv.R

/**
 * Omnia's typefaces, as on omniastream.com: Source Serif 4 for text, IBM Plex Mono for small labels. Bundled in the
 * app (not downloaded). Latin subset, the same files as the phone app (SIL Open Font Licence, assets/omnia-fonts/);
 * letters outside it, such as titles in other scripts, fall back to the TV's own fonts.
 */
object OmniaTvFonts {
	val Serif = FontFamily(
		Font(R.font.source_serif_4_regular, FontWeight.Normal),
		Font(R.font.source_serif_4_italic, FontWeight.Normal, FontStyle.Italic),
		Font(R.font.source_serif_4_semibold, FontWeight.SemiBold),
		Font(R.font.source_serif_4_semibold_italic, FontWeight.SemiBold, FontStyle.Italic),
	)
	val Mono = FontFamily(
		Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
		Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
		Font(R.font.ibm_plex_mono_medium, FontWeight.SemiBold),
	)
}
