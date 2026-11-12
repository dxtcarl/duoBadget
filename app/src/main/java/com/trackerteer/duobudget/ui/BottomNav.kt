package com.trackerteer.duobudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trackerteer.duobudget.ui.theme.CardWhite
import com.trackerteer.duobudget.ui.theme.Hairline
import com.trackerteer.duobudget.ui.theme.InkMuted
import com.trackerteer.duobudget.ui.theme.Teal

/**
 * Three-tab bar: money dashboard, live shopping list, finished receipts.
 * Small hand-rolled version so the project needs no navigation library.
 */
@Composable
fun DuoBottomNav(current: AppScreen, onSelect: (AppScreen) -> Unit) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Hairline)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardWhite)
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NavTab(
                label = "Budget",
                icon = Icons.Filled.Home,
                selected = current == AppScreen.BUDGET,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AppScreen.BUDGET) }
            )
            NavTab(
                label = "Shopping",
                icon = Icons.Filled.ShoppingCart,
                selected = current == AppScreen.SHOPPING,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AppScreen.SHOPPING) }
            )
            NavTab(
                label = "History",
                icon = Icons.Filled.DateRange,
                selected = current == AppScreen.HISTORY,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AppScreen.HISTORY) }
            )
        }
    }
}

@Composable
private fun NavTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) Teal else InkMuted
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Teal.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
        if (selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Teal)
            )
        }
    }
}
