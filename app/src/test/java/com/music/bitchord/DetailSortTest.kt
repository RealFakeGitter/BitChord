package com.music.bitchord

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.LocalMusicSort
import com.music.bitchord.data.settings.SongSort
import com.music.bitchord.data.sortedForLibrary
import com.music.bitchord.ui.screens.sortedForDetail
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Most played and Custom detail sorts. */
class DetailSortTest {

    private fun song(id: String, setVideoId: String? = null) = Song(
        videoId = id,
        title = id,
        artist = "Artist",
        thumbnailUrl = null,
        setVideoId = setVideoId,
    )

    @Test
    fun `most played ranks by play count and keeps ties in page order`() {
        val a = song("a")
        val b = song("b")
        val c = song("c")
        val d = song("d")
        val sorted = listOf(a, b, c, d).sortedForDetail(
            SongSort.MOST_PLAYED,
            playCounts = mapOf("b" to 5, "c" to 5, "d" to 1),
        )
        assertEquals(listOf("b", "c", "d", "a"), sorted.map { it.videoId })
    }

    @Test
    fun `most played without any counts leaves the order alone`() {
        val list = listOf(song("a"), song("b"), song("c"))
        assertEquals(list, list.sortedForDetail(SongSort.MOST_PLAYED, emptyMap()))
    }

    @Test
    fun `custom order follows the dragged keys and puts new tracks last`() {
        val a = song("a", setVideoId = "entry-a")
        val b = song("b", setVideoId = "entry-b")
        val c = song("c", setVideoId = "entry-c")
        val added = song("new")
        val sorted = listOf(a, b, c, added).sortedForDetail(
            SongSort.CUSTOM,
            customOrder = listOf("entry-c", "entry-a", "entry-b"),
        )
        assertEquals(listOf("c", "a", "b", "new"), sorted.map { it.videoId })
    }

    @Test
    fun `custom order without a saved order leaves the page as it came`() {
        val list = listOf(song("a"), song("b"))
        assertEquals(list, list.sortedForDetail(SongSort.CUSTOM, customOrder = null))
        assertEquals(list, list.sortedForDetail(SongSort.CUSTOM, customOrder = emptyList()))
    }

    @Test
    fun `folder custom order follows the dragged file keys and puts new tracks last`() {
        val a = song("file-a").copy(localUri = "file:///a.mp3")
        val b = song("file-b").copy(localUri = "file:///b.mp3")
        val c = song("file-c").copy(localUri = "file:///c.mp3")
        val added = song("file-new").copy(localUri = "file:///new.mp3")
        val sorted = listOf(a, b, c, added).sortedForLibrary(
            LocalMusicSort.CUSTOM,
            customOrder = listOf("file:///c.mp3", "file:///a.mp3", "file:///b.mp3"),
        )
        assertEquals(listOf("file-c", "file-a", "file-b", "file-new"), sorted.map { it.videoId })
    }
}
