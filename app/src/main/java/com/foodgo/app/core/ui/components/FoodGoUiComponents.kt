package com.foodgo.app.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.foodgo.app.core.assets.FoodAssetRegistry
import com.foodgo.app.core.ui.theme.NonVegCrimson
import com.foodgo.app.core.ui.theme.RatingGold
import com.foodgo.app.core.ui.theme.VegEmerald
import com.foodgo.app.data.local.entity.RestaurantEntity
import com.foodgo.app.data.remote.FirestoreCollections
import com.foodgo.app.domain.repository.AddToCartResult

@Composable
fun VegNonVegBadge(isVeg: Boolean, modifier: Modifier = Modifier) {
    val tint = if (isVeg) VegEmerald else NonVegCrimson
    Box(
        modifier = modifier
            .size(16.dp)
            .border(BorderStroke(1.5.dp, tint), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(tint)
        )
    }
}

@Composable
fun RestaurantSummaryCard(
    restaurant: RestaurantEntity,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOpen = restaurant.status == FirestoreCollections.STATUS_ACTIVE
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            Box {
                Image(
                    painter = painterResource(id = FoodAssetRegistry.resolve(restaurant.imageKey)),
                    contentDescription = restaurant.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )
                Badge(
                    containerColor = if (isOpen) VegEmerald else NonVegCrimson,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(if (isOpen) "Open" else "Closed", modifier = Modifier.padding(horizontal = 4.dp))
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove ${restaurant.name} from favorites" else "Save ${restaurant.name} to favorites",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = restaurant.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = RatingGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${restaurant.ratingAvg} (${restaurant.ratingCount})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    text = restaurant.cuisinesCsv,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${restaurant.locality} • ₹${restaurant.costForTwo} for two",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RestaurantConflictDialog(
    conflict: AddToCartResult.RestaurantConflict,
    onKeepExisting: () -> Unit,
    onReplaceCart: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onKeepExisting,
        title = { Text("Replace Cart Items?") },
        text = {
            Text(
                "Your cart already contains items from ${conflict.existingRestaurantName}. " +
                    "Orders must come from one restaurant at a time. Clear it and add from ${conflict.newRestaurantName}?"
            )
        },
        dismissButton = {
            TextButton(onClick = onKeepExisting) {
                Text("Keep Existing Cart")
            }
        },
        confirmButton = {
            Button(onClick = onReplaceCart) {
                Text("Clear & Add Item")
            }
        }
    )
}
