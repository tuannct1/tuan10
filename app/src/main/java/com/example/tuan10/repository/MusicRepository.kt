package com.example.tuan10.repository

import com.example.tuan10.model.Song

object MusicRepository {
    var songList: List<Song> = emptyList()
    var currentIndex: Int = -1
    fun getCurrentSong(): Song? {
        return songList.getOrNull(currentIndex)
    }

    fun getNextSong(): Song? {
        if (songList.isEmpty()) {
            return null
        }
        currentIndex = (currentIndex + 1) % songList.size
        return getCurrentSong()
    }

    fun getPreviousSong(): Song? {
        if (songList.isEmpty()) {
            return null
        }
        val previousIndex = currentIndex - 1

        currentIndex = if (previousIndex < 0) {
            songList.size - 1
        } else {
            previousIndex
        }
        return getCurrentSong()
    }
}