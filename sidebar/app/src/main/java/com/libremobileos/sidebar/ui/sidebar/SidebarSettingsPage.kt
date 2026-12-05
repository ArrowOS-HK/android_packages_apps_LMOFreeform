package com.libremobileos.sidebar.ui.sidebar

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.libremobileos.sidebar.R
import com.libremobileos.sidebar.bean.SidebarAppInfo
import com.libremobileos.sidebar.ui.theme.rememberDrawablePainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SidebarSettingsPage(
    viewModel: SidebarSettingsViewModel
) {
    var mainChecked by rememberSaveable { mutableStateOf(viewModel.getSidebarEnabled()) }
    val context = LocalContext.current
    val themedIconsProp = "sidebar_themed_icons"
    var isThemedIconsEnabled by remember {
        mutableStateOf(
            Settings.System.getInt(
                context.contentResolver,
                themedIconsProp,
                0
            ) == 1
        )
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.sidebar_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { (context as? Activity)?.finish() }) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val onMainToggle: (Boolean) -> Unit = { checked ->
                if (viewModel.isEnabled) {
                    mainChecked = checked
                    viewModel.setSidebarEnabled(checked)
                    if (!checked) {
                        viewModel.deleteAllSidebarApps()
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (mainChecked) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = viewModel.isEnabled) { onMainToggle(!mainChecked) }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.enable_sideline),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = mainChecked,
                        enabled = viewModel.isEnabled,
                        onCheckedChange = onMainToggle
                    )
                }
            }

            val onThemedIconsToggle: (Boolean) -> Unit = { checked ->
                isThemedIconsEnabled = checked
                Settings.System.putInt(
                    context.contentResolver,
                    themedIconsProp,
                    if (checked) 1 else 0
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemedIconsToggle(!isThemedIconsEnabled) }
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.sidebar_themed_icons_label),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isThemedIconsEnabled,
                    onCheckedChange = onThemedIconsToggle
                )
            }

            if (mainChecked) {
                SidebarAppList(
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun SidebarAppList(
    viewModel: SidebarSettingsViewModel,
    modifier: Modifier = Modifier
) {
    val sidebarApps by viewModel.appListFlow.collectAsState()
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.sidebar_app_setting_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(sidebarApps) { appInfo ->
                SidebarAppListItem(
                    appInfo = appInfo,
                    onCheckedChange = { isChecked ->
                        if (isChecked) {
                            viewModel.addSidebarApp(appInfo)
                        } else {
                            viewModel.deleteSidebarApp(appInfo)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SidebarAppListItem(
    appInfo: SidebarAppInfo,
    onCheckedChange: (Boolean) -> Unit
) {
    var appChecked by rememberSaveable { mutableStateOf(appInfo.isSidebarApp) }
    val onToggle: (Boolean) -> Unit = { checked ->
        appChecked = checked
        onCheckedChange(checked)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!appChecked) }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = rememberDrawablePainter(appInfo.icon),
            contentDescription = appInfo.label,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = appInfo.label,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = appChecked,
            onCheckedChange = onToggle
        )
    }
}
