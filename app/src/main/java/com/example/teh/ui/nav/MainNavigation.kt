package com.example.teh.ui.nav

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomMenu(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Filled.Home),
    Activity("Batch", Icons.AutoMirrored.Filled.List),
    Scan("Scan", Icons.Filled.CameraAlt),
    Profile("Profile", Icons.Filled.Person)
}

@Composable
fun BottomNavigationBar(
    selected: BottomMenu,
    onSelect: (BottomMenu) -> Unit,
    notificationCount: Int
) {
    NavigationBar(containerColor = Color(0xFF12141E)) {
        BottomMenu.values().forEach {
            NavigationBarItem(
                selected = it == selected,
                onClick = { onSelect(it) },
                icon = {
                    Box {
                        Icon(it.icon, contentDescription = null, tint = Color.White)
                        if (it == BottomMenu.Activity && notificationCount > 0) {
                            Badge(containerColor = Color.Red) {
                                Text(notificationCount.toString())
                            }
                        }
                    }
                },
                label = {
                    Text(it.label, color = Color.White)
                }
            )
        }
    }
}
