package com.proxioid.app.features.settings

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.dangerous.PostNotificationsPermission
import com.hjq.permissions.permission.special.ManageExternalStoragePermission
import com.hjq.permissions.permission.special.RequestIgnoreBatteryOptimizationsPermission
import com.proxioid.app.R
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val GroupShape = RoundedCornerShape(16.dp)

private const val PREF_NAME = "app_settings"
private const val KEY_LANGUAGE = "language"

fun getLanguageIndex(context: Context): Int {
    val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    return prefs.getInt(KEY_LANGUAGE, 0)
}

fun setLanguage(context: Context, index: Int) {
    val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    prefs.edit().putInt(KEY_LANGUAGE, index).apply()
    (context as? Activity)?.recreate()
}

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues = PaddingValues(),
    onNavigateToAbout: () -> Unit,
    onNavigateToLogs: () -> Unit = {},
    viewModel: SettingsViewModel = SettingsViewModel()
) {
    val context = LocalContext.current
    var isDarkMode by remember { mutableStateOf(false) }
    var languageIndex by remember { mutableIntStateOf(getLanguageIndex(context)) }

    val storagePermission = remember { ManageExternalStoragePermission() }
    var hasStoragePermissionState by remember {
        mutableStateOf(XXPermissions.isGrantedPermission(context, storagePermission))
    }
    fun requestStoragePermission() {
        XXPermissions.with(context)
            .permission(storagePermission)
            .request(object : com.hjq.permissions.OnPermissionCallback {
                override fun onPermissionResult(grantedList: MutableList<com.hjq.permissions.permission.base.IPermission>, deniedList: MutableList<com.hjq.permissions.permission.base.IPermission>) {
                    hasStoragePermissionState = deniedList.isEmpty()
                }
            })
    }

    val batteryPermission = remember { RequestIgnoreBatteryOptimizationsPermission() }
    var isBatteryOptimized by remember {
        mutableStateOf(XXPermissions.isGrantedPermission(context, batteryPermission))
    }
    fun requestIgnoreBattery() {
        XXPermissions.with(context)
            .permission(batteryPermission)
            .request(object : com.hjq.permissions.OnPermissionCallback {
                override fun onPermissionResult(grantedList: MutableList<com.hjq.permissions.permission.base.IPermission>, deniedList: MutableList<com.hjq.permissions.permission.base.IPermission>) {
                    isBatteryOptimized = deniedList.isEmpty()
                }
            })
    }

    val notificationPermission = remember { PostNotificationsPermission() }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                XXPermissions.isGrantedPermission(context, notificationPermission)
            } else true
        )
    }
    fun requestNotificationPermission() {
        XXPermissions.with(context)
            .permission(notificationPermission)
            .request(object : com.hjq.permissions.OnPermissionCallback {
                override fun onPermissionResult(grantedList: MutableList<com.hjq.permissions.permission.base.IPermission>, deniedList: MutableList<com.hjq.permissions.permission.base.IPermission>) {
                    hasNotificationPermission = deniedList.isEmpty()
                }
            })
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(title = stringResource(R.string.settings))
        }
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // ── Group: 外观 ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GroupShape)
                    .background(MiuixTheme.colorScheme.surface)
            ) {
                OverlayDropdownPreference(
                    title = stringResource(R.string.theme),
                    items = listOf(stringResource(R.string.light), stringResource(R.string.dark)),
                    selectedIndex = if (isDarkMode) 1 else 0,
                    summary = if (isDarkMode) stringResource(R.string.dark) else stringResource(R.string.light),
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Theme,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    onSelectedIndexChange = { isDarkMode = it == 1 }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                OverlayDropdownPreference(
                    title = stringResource(R.string.language),
                    items = listOf(stringResource(R.string.follow_system), "English", "简体中文"),
                    selectedIndex = languageIndex,
                    summary = listOf(stringResource(R.string.follow_system), "English", "简体中文")[languageIndex],
                    onSelectedIndexChange = { index ->
                        languageIndex = index
                        setLanguage(context, index)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Group: 系统 ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GroupShape)
                    .background(MiuixTheme.colorScheme.surface)
            ) {
                BasicComponent(
                    title = stringResource(R.string.notification_permission),
                    summary = if (hasNotificationPermission) stringResource(R.string.notification_granted) else stringResource(R.string.notification_not_granted),
                    startAction = {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    endActions = {
                        if (!hasNotificationPermission) {
                            TextButton(
                                text = stringResource(R.string.authorize),
                                onClick = { requestNotificationPermission() }
                            )
                        }
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                BasicComponent(
                    title = stringResource(R.string.storage_permission),
                    summary = if (hasStoragePermissionState) stringResource(R.string.storage_granted) else stringResource(R.string.storage_not_granted),
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Folder,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    endActions = {
                        if (!hasStoragePermissionState) {
                            TextButton(
                                text = stringResource(R.string.authorize),
                                onClick = { requestStoragePermission() }
                            )
                        }
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                BasicComponent(
                    title = stringResource(R.string.background_protection),
                    summary = if (isBatteryOptimized) stringResource(R.string.background_whitelisted) else stringResource(R.string.background_not_whitelisted),
                    startAction = {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    endActions = {
                        if (!isBatteryOptimized) {
                            TextButton(
                                text = stringResource(R.string.authorize),
                                onClick = { requestIgnoreBattery() }
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Group: 其他 ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GroupShape)
                    .background(MiuixTheme.colorScheme.surface)
            ) {
                BasicComponent(
                    title = stringResource(R.string.logs),
                    summary = stringResource(R.string.logs_summary),
                    onClick = onNavigateToLogs,
                    startAction = {
                        Icon(
                            imageVector = Icons.Default.Terminal,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.ChevronForward,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                BasicComponent(
                    title = stringResource(R.string.about),
                    summary = stringResource(R.string.version),
                    onClick = onNavigateToAbout,
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Info,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    },
                    endActions = {
                        Icon(
                            imageVector = MiuixIcons.ChevronForward,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
