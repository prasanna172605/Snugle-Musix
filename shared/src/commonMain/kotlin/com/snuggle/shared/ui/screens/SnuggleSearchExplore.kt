package com.snuggle.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

internal data class SnuggleExploreCategory(
    val title: String,
    val searchQuery: String,
    val startColor: Color,
    val endColor: Color,
    val imageUrl: String,
)

private val SNUGGLE_EXPLORE_CATEGORIES =
    listOf(
        SnuggleExploreCategory(
            title = "Live Music",
            searchQuery = "Live Concert Music",
            startColor = Color(0xFF1E2124),
            endColor = Color(0xFF0F1012),
            imageUrl = "https://images.unsplash.com/photo-1501386761578-eac5c94b800a?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Hits",
            searchQuery = "Top Hits",
            startColor = Color(0xFFF59E0B),
            endColor = Color(0xFFD97706),
            imageUrl = "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Alternative",
            searchQuery = "Alternative Rock",
            startColor = Color(0xFF84CC16),
            endColor = Color(0xFF65A30D),
            imageUrl = "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Pop",
            searchQuery = "Pop Hits",
            startColor = Color(0xFFEC4899),
            endColor = Color(0xFFDB2777),
            imageUrl = "https://images.unsplash.com/photo-1529626455594-4ff0802cfb7e?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Hip-Hop",
            searchQuery = "Hip Hop",
            startColor = Color(0xFF3B82F6),
            endColor = Color(0xFF1D4ED8),
            imageUrl = "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Country",
            searchQuery = "Country Music",
            startColor = Color(0xFFD97706),
            endColor = Color(0xFFB45309),
            imageUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Rock",
            searchQuery = "Rock Classics",
            startColor = Color(0xFFEF4444),
            endColor = Color(0xFFB91C1C),
            imageUrl = "https://images.unsplash.com/photo-1498038432885-c6f3f1b912ee?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Dance",
            searchQuery = "Dance Electronic",
            startColor = Color(0xFF8B5CF6),
            endColor = Color(0xFF6D28D9),
            imageUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "R&B",
            searchQuery = "R&B Soul",
            startColor = Color(0xFFF43F5E),
            endColor = Color(0xFFE11D48),
            imageUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Chill",
            searchQuery = "Chill Lo-Fi",
            startColor = Color(0xFF06B6D4),
            endColor = Color(0xFF0E7490),
            imageUrl = "https://images.unsplash.com/photo-1459749411175-04bf5292ceea?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Workout",
            searchQuery = "Workout Energy",
            startColor = Color(0xFFF97316),
            endColor = Color(0xFFC2410C),
            imageUrl = "https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Party",
            searchQuery = "Party Mix",
            startColor = Color(0xFFA855F7),
            endColor = Color(0xFF7E22CE),
            imageUrl = "https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Focus",
            searchQuery = "Deep Focus Study",
            startColor = Color(0xFF14B8A6),
            endColor = Color(0xFF0F766E),
            imageUrl = "https://images.unsplash.com/photo-1434030216411-0b793f4b4173?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Electronic",
            searchQuery = "Electronic EDM",
            startColor = Color(0xFF0284C7),
            endColor = Color(0xFF0369A1),
            imageUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "K-Pop",
            searchQuery = "K-Pop Hits",
            startColor = Color(0xFFD946EF),
            endColor = Color(0xFFA21CAF),
            imageUrl = "https://images.unsplash.com/photo-1516280440614-37939bbacd81?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Tamil (Kollywood)",
            searchQuery = "Tamil Hits Kollywood",
            startColor = Color(0xFFD97706),
            endColor = Color(0xFF92400E),
            imageUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Telugu (Tollywood)",
            searchQuery = "Telugu Hits Tollywood",
            startColor = Color(0xFF059669),
            endColor = Color(0xFF065F46),
            imageUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Hindi (Bollywood)",
            searchQuery = "Bollywood Hindi Hits",
            startColor = Color(0xFFF59E0B),
            endColor = Color(0xFFB45309),
            imageUrl = "https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Sleep",
            searchQuery = "Sleep Relaxing Music",
            startColor = Color(0xFF334155),
            endColor = Color(0xFF1E293B),
            imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Acoustic",
            searchQuery = "Acoustic Chill",
            startColor = Color(0xFF78350F),
            endColor = Color(0xFF451A03),
            imageUrl = "https://images.unsplash.com/photo-1510915361894-db8b60106cb1?w=450&auto=format&fit=crop&q=80",
        ),
    )

private val SNUGGLE_RECOMMENDED_CATEGORIES =
    listOf(
        SnuggleExploreCategory(
            title = "Trending Now",
            searchQuery = "Top Trending Music 2026",
            startColor = Color(0xFFE63C28),
            endColor = Color(0xFF9F1D0E),
            imageUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "New Releases",
            searchQuery = "New Music Releases",
            startColor = Color(0xFF6366F1),
            endColor = Color(0xFF3730A3),
            imageUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Late Night Vibes",
            searchQuery = "Late Night R&B Chill",
            startColor = Color(0xFF0F172A),
            endColor = Color(0xFF1E293B),
            imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Indie Gems",
            searchQuery = "Indie Alternative Essentials",
            startColor = Color(0xFF10B981),
            endColor = Color(0xFF047857),
            imageUrl = "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Road Trip",
            searchQuery = "Road Trip Sing Along",
            startColor = Color(0xFFF97316),
            endColor = Color(0xFFEA580C),
            imageUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=450&auto=format&fit=crop&q=80",
        ),
        SnuggleExploreCategory(
            title = "Soul & Jazz",
            searchQuery = "Jazz Soul Classics",
            startColor = Color(0xFF4338CA),
            endColor = Color(0xFF312E81),
            imageUrl = "https://images.unsplash.com/photo-1511192336575-5a79af67a629?w=450&auto=format&fit=crop&q=80",
        ),
    )

@Composable
internal fun SnuggleSearchExploreGrid(
    contentPadding: PaddingValues,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSearchTab by rememberSaveable { mutableStateOf(0) }
    val items = if (selectedSearchTab == 0) SNUGGLE_EXPLORE_CATEGORIES else SNUGGLE_RECOMMENDED_CATEGORIES
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("Explore", "Recommendation").forEachIndexed { idx, label ->
                val isSelected = selectedSearchTab == idx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { selectedSearchTab = idx }
                            .padding(vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items = items, key = { it.title }) { category ->
                SnuggleExploreCategoryCard(
                    category = category,
                    onClick = { onCategoryClick(category.searchQuery) },
                )
            }
        }
    }
}

@Composable
private fun SnuggleExploreCategoryCard(
    category: SnuggleExploreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(category.startColor, category.endColor)))
                .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = category.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops =
                                arrayOf(
                                    0.0f to category.startColor,
                                    0.25f to category.startColor,
                                    0.48f to category.startColor.copy(alpha = 0.85f),
                                    0.70f to category.startColor.copy(alpha = 0.40f),
                                    1.0f to Color.Transparent,
                                ),
                        ),
                    ),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f)),
                            startY = 60f,
                        ),
                    ),
        )
        Text(
            text = category.title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 21.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 12.dp, end = 24.dp),
        )
    }
}
