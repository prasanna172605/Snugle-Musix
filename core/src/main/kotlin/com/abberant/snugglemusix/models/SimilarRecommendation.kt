package com.abberant.snugglemusix.models

import com.music.innertube.models.YTItem
import com.abberant.snugglemusix.db.entities.LocalItem

data class SimilarRecommendation(
  val title: LocalItem,
  val items: List<YTItem>,
)
