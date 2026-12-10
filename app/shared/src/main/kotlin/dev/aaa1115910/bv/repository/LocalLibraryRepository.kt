package dev.aaa1115910.bv.repository

import dev.aaa1115910.bv.BVApp
import dev.aaa1115910.bv.entity.carddata.VideoCardData
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class WatchHistoryItem(
    val avid: Long,
    val cid: Long = 0L,
    val title: String,
    val cover: String = "",
    val upName: String = "",
    val playedTime: Int = 0,
    val duration: Int = 0,
    val fromSeason: Boolean = false,
    val epid: Int? = null,
    val seasonId: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun progressFraction(): Float? =
        if (duration > 0 && playedTime > 0) {
            (playedTime.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

    fun toVideoCardData(): VideoCardData = VideoCardData(
        avid = avid,
        title = title,
        cover = cover,
        upName = upName,
        time = if (duration > 0) duration.toLong() else null,
        jumpToSeason = fromSeason,
        epId = epid
    )

    fun toPlaylistVideoItem(): PlaylistVideoItem = PlaylistVideoItem(
        avid = avid,
        title = title,
        cover = cover,
        upName = upName,
        jumpToSeason = fromSeason,
        epId = epid
    )
}

@Serializable
data class PlaylistVideoItem(
    val avid: Long,
    val title: String,
    val cover: String = "",
    val upName: String = "",
    val time: Long? = null,
    val jumpToSeason: Boolean = false,
    val epId: Int? = null
) {
    fun toVideoCardData(): VideoCardData = VideoCardData(
        avid = avid,
        title = title,
        cover = cover,
        upName = upName,
        time = time,
        jumpToSeason = jumpToSeason,
        epId = epId
    )
}

fun VideoCardData.toPlaylistVideoItem(): PlaylistVideoItem = PlaylistVideoItem(
    avid = avid,
    title = title,
    cover = cover,
    upName = upName,
    time = time,
    jumpToSeason = jumpToSeason,
    epId = epId
)

@Serializable
data class SubscribedChannel(
    val mid: Long,
    val name: String,
    val face: String = "",
    val subscribedAt: Long = System.currentTimeMillis()
)

@Serializable
data class PlaylistGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val items: List<PlaylistVideoItem> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

object LocalLibraryRepository {
    private val logger = KotlinLogging.logger {}
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private const val WATCH_HISTORY_FILE = "watch_history.json"
    private const val PLAYLISTS_FILE = "playlists.json"
    private const val SUBSCRIPTIONS_FILE = "subscriptions.json"
    private const val MAX_WATCH_HISTORY = 200

    private val lock = Any()

    private val _watchHistoryFlow = MutableStateFlow<List<WatchHistoryItem>>(emptyList())
    val watchHistoryFlow: StateFlow<List<WatchHistoryItem>> = _watchHistoryFlow.asStateFlow()

    private val _progressMapFlow = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val progressMapFlow: StateFlow<Map<Long, Float>> = _progressMapFlow.asStateFlow()

    private val _playlistsFlow = MutableStateFlow<List<PlaylistGroup>>(emptyList())
    val playlistsFlow: StateFlow<List<PlaylistGroup>> = _playlistsFlow.asStateFlow()

    private val _subscriptionsFlow = MutableStateFlow<List<SubscribedChannel>>(emptyList())
    val subscriptionsFlow: StateFlow<List<SubscribedChannel>> = _subscriptionsFlow.asStateFlow()

    init {
        reloadFromDisk()
    }

    private fun refreshProgressMap(items: List<WatchHistoryItem>) {
        _progressMapFlow.value = items.mapNotNull { item ->
            item.progressFraction()?.let { item.avid to it }
        }.toMap()
    }

    fun reloadFromDisk() {
        synchronized(lock) {
            val history = readWatchHistoryFromDisk()
            _watchHistoryFlow.value = history
            refreshProgressMap(history)
            _playlistsFlow.value = readPlaylistsFromDisk()
            _subscriptionsFlow.value = readSubscriptionsFromDisk()
        }
    }

    private fun watchHistoryFile(): File = File(BVApp.context.filesDir, WATCH_HISTORY_FILE)
    private fun playlistsFile(): File = File(BVApp.context.filesDir, PLAYLISTS_FILE)
    private fun subscriptionsFile(): File = File(BVApp.context.filesDir, SUBSCRIPTIONS_FILE)

    private fun readWatchHistoryFromDisk(): List<WatchHistoryItem> = runCatching {
        val file = watchHistoryFile()
        if (!file.exists()) return emptyList()
        json.decodeFromString<List<WatchHistoryItem>>(file.readText())
            .sortedByDescending { it.updatedAt }
            .distinctBy { it.avid }
    }.onFailure {
        logger.warn(it) { "Failed to read watch history" }
    }.getOrDefault(emptyList())

    private fun writeWatchHistoryToDisk(items: List<WatchHistoryItem>) {
        runCatching {
            watchHistoryFile().writeText(json.encodeToString(items))
        }.onFailure {
            logger.warn(it) { "Failed to write watch history" }
        }
    }

    private fun readPlaylistsFromDisk(): List<PlaylistGroup> = runCatching {
        val file = playlistsFile()
        if (!file.exists()) return emptyList()
        json.decodeFromString<List<PlaylistGroup>>(file.readText())
    }.onFailure {
        logger.warn(it) { "Failed to read playlists" }
    }.getOrDefault(emptyList())

    private fun writePlaylistsToDisk(groups: List<PlaylistGroup>) {
        runCatching {
            playlistsFile().writeText(json.encodeToString(groups))
        }.onFailure {
            logger.warn(it) { "Failed to write playlists" }
        }
    }

    fun recordWatchHistory(
        avid: Long,
        cid: Long,
        title: String,
        cover: String = "",
        upName: String = "",
        playedTime: Int = 0,
        duration: Int = 0,
        fromSeason: Boolean = false,
        epid: Int? = null,
        seasonId: Int? = null
    ) {
        if (avid <= 0L || title.isBlank()) return
        synchronized(lock) {
            val current = _watchHistoryFlow.value.toMutableList()
            val existing = current.firstOrNull { it.avid == avid }
            current.removeAll { it.avid == avid }
            val newItem = WatchHistoryItem(
                avid = avid,
                cid = cid,
                title = title,
                cover = cover.ifBlank { existing?.cover.orEmpty() },
                upName = upName.ifBlank { existing?.upName.orEmpty() },
                playedTime = if (playedTime > 0) playedTime else (existing?.playedTime ?: 0),
                duration = if (duration > 0) duration else (existing?.duration ?: 0),
                fromSeason = fromSeason,
                epid = epid ?: existing?.epid,
                seasonId = seasonId ?: existing?.seasonId,
                updatedAt = System.currentTimeMillis()
            )
            current.add(0, newItem)
            val trimmed = if (current.size > MAX_WATCH_HISTORY) {
                current.take(MAX_WATCH_HISTORY)
            } else {
                current
            }
            _watchHistoryFlow.value = trimmed
            refreshProgressMap(trimmed)
            writeWatchHistoryToDisk(trimmed)
        }
    }

    fun updateWatchProgress(avid: Long, playedTime: Int, duration: Int) {
        if (avid <= 0L) return
        synchronized(lock) {
            val current = _watchHistoryFlow.value.toMutableList()
            val existing = current.firstOrNull { it.avid == avid }
            if (existing != null) {
                current.removeAll { it.avid == avid }
                current.add(
                    0,
                    existing.copy(
                        playedTime = playedTime.coerceAtLeast(0),
                        duration = if (duration > 0) duration else existing.duration,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                _watchHistoryFlow.value = current
                refreshProgressMap(current)
                writeWatchHistoryToDisk(current)
            }
        }
    }

    fun removeWatchHistory(avid: Long) {
        synchronized(lock) {
            val updated = _watchHistoryFlow.value.filterNot { it.avid == avid }
            _watchHistoryFlow.value = updated
            refreshProgressMap(updated)
            writeWatchHistoryToDisk(updated)
        }
    }

    fun createPlaylist(name: String, initialItem: PlaylistVideoItem? = null): PlaylistGroup? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null
        synchronized(lock) {
            val current = _playlistsFlow.value.toMutableList()
            val existingIndex = current.indexOfFirst { it.name == trimmedName }
            val resultGroup: PlaylistGroup
            if (existingIndex >= 0) {
                val existing = current[existingIndex]
                val updatedItems = if (initialItem != null && existing.items.none { it.avid == initialItem.avid }) {
                    listOf(initialItem) + existing.items
                } else {
                    existing.items
                }
                resultGroup = existing.copy(items = updatedItems)
                current[existingIndex] = resultGroup
            } else {
                resultGroup = PlaylistGroup(
                    name = trimmedName,
                    items = if (initialItem != null) listOf(initialItem) else emptyList()
                )
                current.add(0, resultGroup)
            }
            _playlistsFlow.value = current
            writePlaylistsToDisk(current)
            return resultGroup
        }
    }

    fun createPlaylistWithItems(name: String, items: List<PlaylistVideoItem>): PlaylistGroup? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null
        val deduped = items.distinctBy { it.avid }
        synchronized(lock) {
            val current = _playlistsFlow.value.toMutableList()
            val existingIndex = current.indexOfFirst { it.name == trimmedName }
            val resultGroup: PlaylistGroup
            if (existingIndex >= 0) {
                val existing = current[existingIndex]
                val existingAvids = existing.items.map { it.avid }.toSet()
                val newItems = deduped.filter { it.avid !in existingAvids }
                resultGroup = existing.copy(items = existing.items + newItems)
                current[existingIndex] = resultGroup
            } else {
                resultGroup = PlaylistGroup(
                    id = UUID.randomUUID().toString(),
                    name = trimmedName,
                    items = deduped
                )
                current.add(0, resultGroup)
            }
            _playlistsFlow.value = current
            writePlaylistsToDisk(current)
            return resultGroup
        }
    }

    fun isVideoInAnyPlaylist(avid: Long): Boolean {
        return _playlistsFlow.value.any { group -> group.items.any { it.avid == avid } }
    }

    fun toggleVideoInPlaylist(groupId: String, item: PlaylistVideoItem) {
        synchronized(lock) {
            val current = _playlistsFlow.value.toMutableList()
            val index = current.indexOfFirst { it.id == groupId }
            if (index < 0) return
            val group = current[index]
            val exists = group.items.any { it.avid == item.avid }
            val updatedItems = if (exists) {
                group.items.filterNot { it.avid == item.avid }
            } else {
                listOf(item) + group.items
            }
            current[index] = group.copy(items = updatedItems)
            _playlistsFlow.value = current
            writePlaylistsToDisk(current)
        }
    }

    fun deletePlaylist(groupId: String) {
        synchronized(lock) {
            val updated = _playlistsFlow.value.filterNot { it.id == groupId }
            _playlistsFlow.value = updated
            writePlaylistsToDisk(updated)
        }
    }

    private fun readSubscriptionsFromDisk(): List<SubscribedChannel> = runCatching {
        val file = subscriptionsFile()
        if (!file.exists()) return emptyList()
        json.decodeFromString<List<SubscribedChannel>>(file.readText())
            .distinctBy { it.mid }
    }.onFailure {
        logger.warn(it) { "Failed to read subscriptions" }
    }.getOrDefault(emptyList())

    private fun writeSubscriptionsToDisk(items: List<SubscribedChannel>) {
        runCatching {
            subscriptionsFile().writeText(json.encodeToString(items))
        }.onFailure {
            logger.warn(it) { "Failed to write subscriptions" }
        }
    }

    fun isSubscribed(mid: Long): Boolean = _subscriptionsFlow.value.any { it.mid == mid }

    fun toggleSubscribeChannel(mid: Long, name: String, face: String = ""): Boolean {
        if (mid <= 0L) return false
        synchronized(lock) {
            val current = _subscriptionsFlow.value.toMutableList()
            val exists = current.any { it.mid == mid }
            val subscribed = if (exists) {
                current.removeAll { it.mid == mid }
                false
            } else {
                current.add(
                    0,
                    SubscribedChannel(
                        mid = mid,
                        name = name.ifBlank { "頻道 $mid" },
                        face = face,
                        subscribedAt = System.currentTimeMillis()
                    )
                )
                true
            }
            _subscriptionsFlow.value = current
            writeSubscriptionsToDisk(current)
            return subscribed
        }
    }

    fun unsubscribeChannel(mid: Long) {
        synchronized(lock) {
            val updated = _subscriptionsFlow.value.filterNot { it.mid == mid }
            _subscriptionsFlow.value = updated
            writeSubscriptionsToDisk(updated)
        }
    }
}
