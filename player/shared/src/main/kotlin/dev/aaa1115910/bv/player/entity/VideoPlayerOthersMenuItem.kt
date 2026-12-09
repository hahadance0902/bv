package dev.aaa1115910.bv.player.entity

import android.content.Context
import dev.aaa1115910.bv.player.shared.R

enum class VideoPlayerOthersMenuItem(private val strRes: Int) {
    PlayMode(R.string.video_player_menu_others_play_mode),
    VideoInfo(0);

    fun getDisplayName(context: Context) = when (this) {
        VideoInfo -> "影片資訊"
        else -> context.getString(strRes)
    }
}