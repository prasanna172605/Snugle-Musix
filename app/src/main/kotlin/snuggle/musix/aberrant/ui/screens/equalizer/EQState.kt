package snuggle.musix.aberrant.ui.screens.equalizer

import snuggle.musix.dsp.core.models.SavedEQProfile

data class EQState(
  val profiles: List<SavedEQProfile> = emptyList(),
  val activeProfileId: String? = null,
  val importStatus: String? = null,
  val error: String? = null,
)
