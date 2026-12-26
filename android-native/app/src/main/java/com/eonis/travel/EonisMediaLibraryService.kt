package com.eonis.travel

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * EONIS Android Auto discovery/dashboard service.
 *
 * Mirrors the proven EONIS TEST MediaLibraryService registration pattern.
 * It exposes browsable information pages only; it does not invent tracks,
 * start silent playback, or advertise fake playable media.
 */
class EonisMediaLibraryService : MediaLibraryService() {
    private var player: ExoPlayer? = null
    private var librarySession: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()
        val idlePlayer = ExoPlayer.Builder(this).build()
        player = idlePlayer

        val callback = object : MediaLibrarySession.Callback {
            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val root = item(ROOT_ID, "EONIS", "Time · Budget overview", browsable = true)
                return Futures.immediateFuture(LibraryResult.ofItem(root, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val all = when (parentId) {
                    ROOT_ID -> listOf(item(DASHBOARD_ID, "Open EONIS dashboard", "Clock and budget summary", true))
                    DASHBOARD_ID -> dashboardItems()
                    else -> emptyList()
                }
                val start = (page * pageSize).coerceAtMost(all.size)
                val end = (start + pageSize).coerceAtMost(all.size)
                return Futures.immediateFuture(
                    LibraryResult.ofItemList(ImmutableList.copyOf(all.subList(start, end)), params)
                )
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<Void>> =
                Futures.immediateFuture(LibraryResult.ofVoid(params))

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
                Futures.immediateFuture(LibraryResult.ofItemList(emptyList(), params))
        }

        librarySession = MediaLibrarySession.Builder(this, idlePlayer, callback).build()
    }

    private fun dashboardItems(): List<MediaItem> {
        val now = Date()
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now)
        val date = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(now)
        val ledgers = LocalData.ledgerEvents(this)
        val entries = LocalData.ledgerEntries(this)
        val selected = ledgers.firstOrNull()
        val selectedEntries = entries.filter { selected != null && it.eventId == selected.id }
        val income = selectedEntries.filter { it.kind == "income" }.sumOf { it.amount }
        val expenses = selectedEntries.filter { it.kind != "income" }.sumOf { it.amount }
        val balance = (selected?.opening ?: 0.0) + income - expenses
        val currency = java.text.NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(balance)
        val incomeText = java.text.NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(income)
        val expenseText = java.text.NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(expenses)

        return listOf(
            item("clock", "LOCAL TIME", time),
            item("date", "DATE", date),
            item("budget", selected?.name ?: "BUDGET", if (selected == null) "Create a ledger in EONIS on your phone" else "Current balance · $currency"),
            item("income", "INCOME", incomeText),
            item("expenses", "EXPENSES", expenseText)
        )
    }

    private fun item(id: String, title: String, subtitle: String, browsable: Boolean = false): MediaItem =
        MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setIsBrowsable(browsable)
                    .setIsPlayable(false)
                    .build()
            )
            .build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    override fun onDestroy() {
        librarySession?.release()
        librarySession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private companion object {
        const val ROOT_ID = "eonis-root"
        const val DASHBOARD_ID = "eonis-dashboard"
    }
}
