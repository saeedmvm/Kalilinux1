package com.kalimobile.app

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kalimobile.ui.neonBorder

private class Tile(@StringRes val title: Int, @DrawableRes val icon: Int, val open: () -> Unit)

@Composable
fun ToolsScreen(modifier: Modifier, onOpenWorkspace: () -> Unit, onOpenManager: () -> Unit, onOpenDesktop: () -> Unit, onOpenNetwork: () -> Unit, onOpenFiles: () -> Unit, onOpenCamera: () -> Unit, onOpenSecurity: () -> Unit, onOpenProcesses: () -> Unit) {
    val tiles = listOf(
        Tile(R.string.tool_desktop, R.drawable.ic_desktop, onOpenDesktop),
        Tile(R.string.tool_packages, R.drawable.ic_package, onOpenManager),
        Tile(R.string.workspace_title, R.drawable.ic_report, onOpenWorkspace),
        Tile(R.string.tool_security, R.drawable.ic_shield, onOpenSecurity),
        Tile(R.string.tool_network, R.drawable.ic_network, onOpenNetwork),
        Tile(R.string.tool_files, R.drawable.ic_folder, onOpenFiles),
        Tile(R.string.tool_camera, R.drawable.ic_camera, onOpenCamera),
        Tile(R.string.processes_title, R.drawable.ic_process, onOpenProcesses),
    )
    ScreenList(R.string.nav_tools, modifier) {
        items(tiles.chunked(2)) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { TileCard(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TileCard(tile: Tile, modifier: Modifier) {
    Surface(
        onClick = tile.open,
        modifier = modifier.height(132.dp),
        shape = CutCornerShape(topEnd = 20.dp, bottomStart = 20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = neonBorder,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(tile.icon),
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(tile.title),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
