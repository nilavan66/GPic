package com.example.gpic.view.component

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.example.gpic.R
import com.google.android.material.button.MaterialButton

class StatusCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val ivStatusIcon: ImageView
    private val tvStatusTitle: TextView
    private val tvStatusMessage: TextView
    private val btnStatusAction: MaterialButton

    init {
        LayoutInflater.from(context).inflate(R.layout.view_status_card, this, true)
        ivStatusIcon = findViewById(R.id.ivStatusIcon)
        tvStatusTitle = findViewById(R.id.tvStatusTitle)
        tvStatusMessage = findViewById(R.id.tvStatusMessage)
        btnStatusAction = findViewById(R.id.btnStatusAction)

        if (attrs != null) {
            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.StatusCardView)
            try {
                val iconRes = typedArray.getResourceId(R.styleable.StatusCardView_statusIcon, 0)
                if (iconRes != 0) {
                    ivStatusIcon.setImageResource(iconRes)
                }
                tvStatusTitle.text =
                    typedArray.getString(R.styleable.StatusCardView_statusTitle).orEmpty()
                tvStatusMessage.text =
                    typedArray.getString(R.styleable.StatusCardView_statusMessage).orEmpty()
                btnStatusAction.text =
                    typedArray.getString(R.styleable.StatusCardView_statusButtonText).orEmpty()
            } finally {
                typedArray.recycle()
            }
        }
    }

    fun setOnActionClickListener(listener: OnClickListener) {
        btnStatusAction.setOnClickListener(listener)
    }
}
