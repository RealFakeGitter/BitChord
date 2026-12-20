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
