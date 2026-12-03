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
import org.jellyfin.sdk.model.api.BaseItemDto

object OmniaTvBooks {
	/** The file type of a book item (Jellyfin's container field, else the file name's ending). */
	private fun extensionOf(item: BaseItemDto): String? =
		item.container?.lowercase()?.takeIf { it.isNotBlank() } ?: item.path?.substringAfterLast('.', "")?.lowercase()

	/** Opens [item] in the reader at the member's saved place. EPUB, PDF and CBZ are read here; other types say so. */
	fun open(context: Context, item: BaseItemDto) {
		val format = BookFormat.from(extensionOf(item))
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
