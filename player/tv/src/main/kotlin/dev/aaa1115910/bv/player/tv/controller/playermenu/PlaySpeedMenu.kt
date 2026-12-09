package dev.aaa1115910.bv.player.tv.controller.playermenu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.aaa1115910.bv.player.entity.LocalVideoPlayerConfigData
import dev.aaa1115910.bv.player.tv.controller.MenuFocusState
import dev.aaa1115910.bv.player.tv.controller.playermenu.component.RadioMenuList

@Composable
fun PlaySpeedMenuList(
    modifier: Modifier = Modifier,
    onPlaySpeedChange: (Float) -> Unit,
    onFocusStateChange: (MenuFocusState) -> Unit
) {
    val videoPlayerConfigData = LocalVideoPlayerConfigData.current
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val selectedIndex = speeds.indexOfFirst { it == videoPlayerConfigData.currentVideoSpeed }
        .takeIf { it >= 0 } ?: 2

    Row(
        modifier = modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        RadioMenuList(
            modifier = Modifier
                .width(216.dp)
                .padding(horizontal = 8.dp),
            items = speeds.map { "${it}x" },
            selected = selectedIndex,
            onSelectedChanged = { index ->
                onPlaySpeedChange(speeds[index])
            },
            onFocusBackToParent = {
                onFocusStateChange(MenuFocusState.MenuNav)
            }
        )
    }
}
