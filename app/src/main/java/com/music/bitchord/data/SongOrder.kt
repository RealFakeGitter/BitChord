package com.music.bitchord.data

import com.music.bitchord.data.model.Song

/**
 * What a custom [com.music.bitchord.data.settings.SongSort.CUSTOM] order
 * stores to name a track on its page:
 *
 * - a YouTube playlist's entry id ([Song.setVideoId]) when the row carries
 *   one, because the same song can sit in a playlist twice and only that id
 *   tells the two entries apart;
 * - else the file itself ([Song.localUri]) for a device track;
 * - else its video id, the ordinary catalogue identity.
 */
val Song.orderKey: String
    get() = setVideoId ?: localUri ?: videoId

/**
 * This list in the order the user dragged it into, named by [orderKey].
 * Tracks missing from [customOrder] — added since, or never seen — keep
 * their running order at the foot. An absent or empty order leaves the list
 * exactly as it came.
 */
fun List<Song>.sortedByCustomOrder(customOrder: List<String>?): List<Song> {
    if (customOrder.isNullOrEmpty()) return this
    val rank = HashMap<String, Int>(customOrder.size)
    customOrder.forEachIndexed { index, key -> rank.putIfAbsent(key, index) }
    return withIndex()
        .sortedWith(
            compareBy<IndexedValue<Song>> { (_, song) -> rank[song.orderKey] ?: Int.MAX_VALUE }
                .thenBy { (position, _) -> position },
        )
        .map { it.value }
}
