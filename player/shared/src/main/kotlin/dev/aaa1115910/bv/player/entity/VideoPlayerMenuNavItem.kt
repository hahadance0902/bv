package dev.aaa1115910.bv.player.entity

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import dev.aaa1115910.bv.player.shared.R

enum class VideoPlayerMenuNavItem(private val strRes: Int, val icon: ImageVector) {
    Picture(R.string.video_player_menu_nav_picture, Icons.Outlined.Image),
    Danmaku(R.string.video_player_menu_nav_danmaku, Icons.Outlined.ClearAll),
    ClosedCaption(R.string.video_player_menu_nav_subtitle, Icons.Outlined.ClosedCaption),
    PlaySpeed(0, Icons.Outlined.Speed),
    Others(R.string.video_player_menu_nav_others, Icons.Outlined.MoreVert),
    Share(0, Icons.Outlined.Share);

    fun getDisplayName(context: Context) = when (this) {
        PlaySpeed -> "播放速度"
        Share -> "分享"
        else -> context.getString(strRes)
    }
}