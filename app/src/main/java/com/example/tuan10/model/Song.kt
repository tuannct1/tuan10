package com.example.tuan10.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.tuan10.R

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri,
    val duration: Int
)
fun getAlbumArtFromUri(context: Context, uri: Uri): Bitmap? {
    val retriever = MediaMetadataRetriever()
    var bitmap: Bitmap? = null
    try {
        retriever.setDataSource(context, uri)
        val artBytes = retriever.embeddedPicture
        if (artBytes != null) {
            bitmap = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    } finally {
        try {
            retriever.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Nếu file MP3 không có ảnh nhúng bên trong thì dùng ảnh mặc định trong drawable
    return bitmap ?: ContextCompat.getDrawable(context, R.drawable.music_svgrepo_com)?.toBitmap()
}