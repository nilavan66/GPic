package com.example.gpic.view.detail

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.gpic.R
import com.example.gpic.model.PhotoEntity

class PhotoPagerAdapter(
    private val onPhotoClick: () -> Unit
) : ListAdapter<PhotoEntity, PhotoPagerAdapter.PhotoPageViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoPageViewHolder {
        val itemView = LayoutInflater.from(parent.context).inflate(
            R.layout.item_photo_pager,
            parent,
            false
        )
        return PhotoPageViewHolder(itemView, onPhotoClick)
    }

    override fun onBindViewHolder(holder: PhotoPageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PhotoPageViewHolder(
        itemView: View,
        private val onPhotoClick: () -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivPhoto)

        fun bind(photo: PhotoEntity) {
            Glide.with(ivPhoto)
                .load(photo.uri)
                .fitCenter()
                .into(ivPhoto)

            ivPhoto.setOnClickListener { onPhotoClick() }
        }
    }

    companion object {
        private object DiffCallback : DiffUtil.ItemCallback<PhotoEntity>() {
            override fun areItemsTheSame(oldItem: PhotoEntity, newItem: PhotoEntity): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: PhotoEntity, newItem: PhotoEntity): Boolean =
                oldItem == newItem
        }
    }
}
