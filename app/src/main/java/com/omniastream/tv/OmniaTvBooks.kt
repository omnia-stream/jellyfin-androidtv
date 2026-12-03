/*
 * Omnia additions (TV): opens a book in Omnia's own reader (D-071).
 * Copyright (C) 2026 Omnia Stream, LLC
 * GPL-2.0-or-later. See the licence file at the root of this repository.
 */
package com.omniastream.tv

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.omniastream.reader.BookFormat
import com.omniastream.reader.PageReaderActivity
import com.omniastream.reader.ReaderActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.userLibraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.koin.core.context.GlobalContext

object OmniaTvBooks {
	/** The file type of a book item (Jellyfin's container field, else the file name's ending). */
	private fun extensionOf(item: BaseItemDto): String? =
		item.container?.lowercase()?.takeIf { it.isNotBlank() } ?: item.path?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }

	/**
	 * Opens [item] in the reader at the member's saved place. EPUB, PDF and CBZ are read here; other types say so.
	 * The current item is always fetched first: rows and grids hold older copies, so they can miss the file name and
	 * the place saved from another device. If the server can't be reached the copy in hand is used.
	 */
	fun open(context: Context, item: BaseItemDto) {
		CoroutineScope(Dispatchers.Main).launch {
			val fetched = withContext(Dispatchers.IO) {
				runCatching {
					val api = GlobalContext.get().get<ApiClient>()
					api.userLibraryApi.getItem(itemId = item.id, userId = GlobalContext.get().get<org.jellyfin.androidtv.auth.repository.SessionRepository>().currentSession.value?.userId).content
				}.getOrNull()
			}
			val full = fetched ?: item
			start(context, full, extensionOf(full) ?: extensionOf(item))
		}
	}

	private fun start(context: Context, item: BaseItemDto, extension: String?) {
		val format = BookFormat.from(extension)
		if (format == null) {
			Toast.makeText(context, "This book type can't be read on TV yet.", Toast.LENGTH_LONG).show()
			return
		}
		context.startActivity(
			Intent(context, if (format.paged) PageReaderActivity::class.java else ReaderActivity::class.java)
				.putExtra(ReaderActivity.EXTRA_ITEM_ID, item.id.toString().replace("-", ""))
				.putExtra(ReaderActivity.EXTRA_NAME, item.name.orEmpty().take(500))
				.putExtra(ReaderActivity.EXTRA_FORMAT, format.name)
				.putExtra(ReaderActivity.EXTRA_START_TICKS, (item.userData?.playbackPositionTicks ?: 0L).coerceAtLeast(0)),
		)
	}
}
