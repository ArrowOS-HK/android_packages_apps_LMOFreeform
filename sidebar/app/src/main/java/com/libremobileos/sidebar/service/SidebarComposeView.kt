package com.libremobileos.sidebar.service

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.libremobileos.sidebar.bean.AppInfo
import com.libremobileos.sidebar.ui.theme.rememberDrawablePainter
import com.libremobileos.sidebar.ui.theme.surfaceContainer
import com.libremobileos.sidebar.utils.ThemedIconHelper

@Composable
fun SidebarComposeView(
    viewModel: ServiceViewModel,
    onClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val sidebarAppList by viewModel.sidebarAppListFlow.collectAsState()
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val isThemedIconsEnabled = ThemedIconHelper.isThemedIconsEnabled(context)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        LazyColumn {
            item {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(
                        id = com.libremobileos.sidebar.R.drawable.ic_all
                    ),
                    tint = MaterialTheme.colorScheme.onSurface,
                    contentDescription = viewModel.allAppActivity.label,
                    modifier = Modifier
                        .size(50.dp)
                        .padding(8.dp)
                        .clickable {
                            onClick(viewModel.allAppActivity)
                        }
                )
            }
            items(sidebarAppList) { appInfo ->
                val resolvedIcon = remember(appInfo, isThemedIconsEnabled, isDark) {
                    ThemedIconHelper.resolveIcon(
                        context = context,
                        appInfo = appInfo,
                        themedEnabled = isThemedIconsEnabled,
                        isDark = isDark
                    )
                }
                Image(
                    painter = rememberDrawablePainter(drawable = resolvedIcon),
                    contentDescription = appInfo.label,
                    modifier = Modifier
                        .size(50.dp)
                        .padding(8.dp)
                        .clickable {
                            onClick(appInfo)
                        }
                )
            }
        }
    }
}
