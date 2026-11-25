package com.carmultimedia.app

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import java.io.File

data class Track(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val folder: String,
)

object MusicLibrary {

    @Suppress("DEPRECATION")
    fun load(context: Context): List<Track> {
        val out = ArrayList<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DATA,
        )
        try {
            context.contentResolver.query(
                collection, projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0", null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val iId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iTitle = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iArtist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAlbum = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iData = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                while (cursor.moveToNext()) {
                    val path = cursor.getString(iData) ?: ""
                    val file = File(path)
                    val artist = cursor.getString(iArtist)
                    out += Track(
                        uri = ContentUris.withAppendedId(collection, cursor.getLong(iId)),
                        title = cursor.getString(iTitle) ?: file.nameWithoutExtension,
                        artist = if (artist == null || artist == "<unknown>") "" else artist,
                        album = cursor.getString(iAlbum) ?: "",
                        folder = file.parentFile?.name ?: "",
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("MusicLibrary", "query failed", e)
        }
        return out
    }

    fun toMediaItem(t: Track): MediaItem = MediaItem.Builder()
        .setMediaId(t.uri.toString())
        .setUri(t.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setAlbumTitle(t.album)
                .build()
        )
        .build()
}
