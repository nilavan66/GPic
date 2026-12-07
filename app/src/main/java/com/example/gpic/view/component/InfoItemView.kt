package com.example.gpic.view.component

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.example.gpic.R

class InfoItemView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val ivInfoIcon: ImageView
    private val tvInfoTitle: TextView
    private val tvInfoContent: TextView
    private val tvInfoSubtitle: TextView

    init {
        orientation = HORIZONTAL
        LayoutInflater.from(context).inflate(R.layout.view_info_item, this, true)
        ivInfoIcon = findViewById(R.id.ivInfoIcon)
        tvInfoTitle = findViewById(R.id.tvInfoTitle)
        tvInfoContent = findViewById(R.id.tvInfoContent)
        tvInfoSubtitle = findViewById(R.id.tvInfoSubtitle)

        if (attrs != null) {
            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.InfoItemView)
            try {
                val iconRes = typedArray.getResourceId(R.styleable.InfoItemView_infoIcon, 0)
                if (iconRes != 0) {
                    ivInfoIcon.setImageResource(iconRes)
                }
                tvInfoTitle.text =
                    typedArray.getString(R.styleable.InfoItemView_infoTitle).orEmpty()
                tvInfoContent.text =
                    typedArray.getString(R.styleable.InfoItemView_infoContent).orEmpty()
                val subtitle = typedArray.getString(R.styleable.InfoItemView_infoSubtitle)
                setSubtitle(subtitle)
                val boldContent = typedArray.getBoolean(R.styleable.InfoItemView_infoContentBold, true)
                setBoldContent(boldContent)
            } finally {
                typedArray.recycle()
            }
        }
    }

    fun setItem(
        @DrawableRes iconRes: Int,
        title: CharSequence,
        content: CharSequence,
        subtitle: CharSequence? = null,
        boldContent: Boolean = true
    ) {
        ivInfoIcon.setImageResource(iconRes)
        tvInfoTitle.text = title
        tvInfoContent.text = content
        setSubtitle(subtitle)
        setBoldContent(boldContent)
    }

    private fun setSubtitle(subtitle: CharSequence?) {
        if (subtitle.isNullOrBlank()) {
            tvInfoSubtitle.visibility = GONE
            tvInfoSubtitle.text = ""
        } else {
            tvInfoSubtitle.visibility = VISIBLE
            tvInfoSubtitle.text = subtitle
        }
    }

    private fun setBoldContent(bold: Boolean) {
        tvInfoContent.setTypeface(
            null,
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
    }
}
