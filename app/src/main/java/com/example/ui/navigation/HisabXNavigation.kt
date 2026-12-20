package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.PrimaryContainerMint
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.TextSecondary

object HisabXRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TRANSACTIONS = "transactions"
    const val ROUTE_DEBTS = "debts"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_WALLETS = "wallets"
    const val ROUTE_BUDGETS = "budgets"
    const val ROUTE_CATEGORIES = "categories"
    const val ROUTE_ABOUT = "about"
}

data class BottomNavDestination(
    val route: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val bottomNavDestinations = listOf(
    BottomNavDestination(
        route = HisabXRoutes.ROUTE_HOME,
        labelBn = "হোম",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    BottomNavDestination(
        route = HisabXRoutes.ROUTE_TRANSACTIONS,
        labelBn = "লেনদেন",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_transactions"
    ),
    BottomNavDestination(
        route = HisabXRoutes.ROUTE_DEBTS,
        labelBn = "ধার-দেনা",
        selectedIcon = Icons.Filled.Handshake,
        unselectedIcon = Icons.Outlined.Handshake,
        testTag = "nav_debts"
    ),
    BottomNavDestination(
        route = HisabXRoutes.ROUTE_REPORTS,
        labelBn = "রিপোর্ট",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_reports"
    ),
    BottomNavDestination(
        route = HisabXRoutes.ROUTE_SETTINGS,
        labelBn = "সেটিংস",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun HisabXBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    Surface(
        color = CardWhite,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp
    ) {
        NavigationBar(
            containerColor = CardWhite,
            tonalElevation = 0.dp
        ) {
            bottomNavDestinations.forEach { dest ->
                val isSelected = currentRoute == dest.route ||
                    (dest.route == HisabXRoutes.ROUTE_SETTINGS &&
                        currentRoute in listOf(
                            HisabXRoutes.ROUTE_WALLETS,
                            HisabXRoutes.ROUTE_BUDGETS,
                            HisabXRoutes.ROUTE_CATEGORIES,
                            HisabXRoutes.ROUTE_ABOUT
                        ))
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onNavigate(dest.route) },
                    modifier = Modifier.testTag(dest.testTag),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.labelBn
                        )
                    },
                    label = {
                        Text(
                            text = dest.labelBn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryTeal,
                        selectedTextColor = PrimaryTeal,
                        indicatorColor = PrimaryContainerMint,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    }
}

@Composable
fun HisabXNavRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    NavigationRail(
        containerColor = CardWhite
    ) {
        bottomNavDestinations.forEach { dest ->
            val isSelected = currentRoute == dest.route ||
                (dest.route == HisabXRoutes.ROUTE_SETTINGS &&
                    currentRoute in listOf(
                        HisabXRoutes.ROUTE_WALLETS,
                        HisabXRoutes.ROUTE_BUDGETS,
                        HisabXRoutes.ROUTE_CATEGORIES,
                        HisabXRoutes.ROUTE_ABOUT
                    ))
            NavigationRailItem(
                selected = isSelected,
                onClick = { onNavigate(dest.route) },
                modifier = Modifier.testTag("${dest.testTag}_rail"),
                icon = {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.labelBn
                    )
                },
                label = {
                    Text(
                        text = dest.labelBn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = PrimaryTeal,
                    selectedTextColor = PrimaryTeal,
                    indicatorColor = PrimaryContainerMint,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}
