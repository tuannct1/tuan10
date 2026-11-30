package com.example.tuan10.adapter

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tuan10.databinding.ItemSongBinding
import com.example.tuan10.model.Song
import com.example.tuan10.model.getAlbumArtFromUri

@SuppressLint("StaticFieldLeak")
private lateinit var context : Context
class MyAdapter(
    private var songList: List<Song>,
    private val onItemClick: (Int) -> Unit,
) : RecyclerView.Adapter<MyAdapter.SongViewHolder>() {

    class SongViewHolder(val binding: ItemSongBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        context = parent.context
        val binding = ItemSongBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SongViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = songList[position]

        holder.binding.tvItemTitle.text = song.title
        holder.binding.tvItemArtist.text = song.artist
        holder.binding.ivItemCover.setImageBitmap(
            getAlbumArtFromUri(
                context,
                song.uri
            )
        )

        holder.itemView.setOnClickListener {
            onItemClick(position)
        }
    }

    override fun getItemCount(): Int = songList.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateSongs(newList: List<Song>) {
        songList = newList
        notifyDataSetChanged()
    }

}