package snuggle.musix.aberrant.models

import com.music.innertube.models.YTItem
import snuggle.musix.aberrant.db.entities.LocalItem

data class SimilarRecommendation(
  val title: LocalItem,
  val items: List<YTItem>,
)
