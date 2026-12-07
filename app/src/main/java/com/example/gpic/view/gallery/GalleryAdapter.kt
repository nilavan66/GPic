package com.example.gpic.view.gallery

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.gpic.databinding.ItemGalleryHeaderBinding
import com.example.gpic.databinding.ItemGalleryPhotoBinding
import com.example.gpic.model.GalleryItem
import com.example.gpic.model.PhotoEntity
import com.example.gpic.utils.DateFormatters

class GalleryAdapter(
    private val onPhotoClick: (PhotoEntity) -> Unit,
    private val onImageLoadError: (PhotoEntity) -> Unit = {}
) : ListAdapter<GalleryItem, RecyclerView.ViewHolder>(DiffCallback) {

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is GalleryItem.Header -> VIEW_TYPE_HEADER
        is GalleryItem.Photo -> VIEW_TYPE_PHOTO
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> HeaderViewHolder(
                ItemGalleryHeaderBinding.inflate(inflater, parent, false)
            )
            else -> PhotoViewHolder(
                ItemGalleryPhotoBinding.inflate(inflater, parent, false),
                onPhotoClick,
                onImageLoadError
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is GalleryItem.Header -> (holder as HeaderViewHolder).bind(item)
            is GalleryItem.Photo -> (holder as PhotoViewHolder).bind(item.photo)
        }
    }

    class HeaderViewHolder(
        private val binding: ItemGalleryHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: GalleryItem.Header) {
            binding.tvDateHeader.text = item.date
        }
    }

    class PhotoViewHolder(
        private val binding: ItemGalleryPhotoBinding,
        private val onPhotoClick: (PhotoEntity) -> Unit,
        private val onImageLoadError: (PhotoEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(photo: PhotoEntity) {
            Glide.with(binding.ivThumbnail)
                .load(photo.uri)
                .centerCrop()
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean
                    ): Boolean {
                        binding.root.post {
                            onImageLoadError(photo)
                        }
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>?,
                        dataSource: DataSource,
                        isFirstResource: Boolean
                    ): Boolean = false
                })
                .into(binding.ivThumbnail)

            val timeText = DateFormatters.formatTime(photo.capturedAt)
            val coordsText = DateFormatters.formatCoordinatesShort(photo.latitude, photo.longitude)
            binding.tvOverlayMeta.text = if (coordsText != null) {
                "$timeText · $coordsText"
            } else {
                timeText
            }

            binding.root.setOnClickListener { onPhotoClick(photo) }
        }
    }

    companion object {
        const val VIEW_TYPE_HEADER = 0
        const val VIEW_TYPE_PHOTO = 1

        private object DiffCallback : DiffUtil.ItemCallback<GalleryItem>() {
            override fun areItemsTheSame(oldItem: GalleryItem, newItem: GalleryItem): Boolean =
                when {
                    oldItem is GalleryItem.Header && newItem is GalleryItem.Header ->
                        oldItem.date == newItem.date
                    oldItem is GalleryItem.Photo && newItem is GalleryItem.Photo ->
                        oldItem.photo.id == newItem.photo.id
                    else -> false
                }

            override fun areContentsTheSame(oldItem: GalleryItem, newItem: GalleryItem): Boolean =
                oldItem == newItem
        }
    }
}
