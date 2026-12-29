package snuggle.musix.aberrant.ui.theme

/** The optional dark neon mode is independent of the album-art accent and other theme modes. */
internal object CyberpunkPalette {
  const val background = 0xFF080D1BL
  const val surface = 0xFF10182BL
  const val raised = 0xFF192640L
  const val variant = 0xFF263450L
  const val primary = 0xFF54F2E8L
  const val onPrimary = 0xFF041C23L
  const val secondary = 0xFFFF79C6L
  const val onSecondary = 0xFF30102AL
  const val tertiary = 0xFFFACC66L
  const val onTertiary = 0xFF291B00L
  const val text = 0xFFEAF4FFL
  const val muted = 0xFFB5C7E0L
  const val outline = 0xFF8497B7L
  const val outlineVariant = 0xFF344969L
  const val error = 0xFFFF9DA8L
  const val onError = 0xFF3B0710L

  fun active(selected: Boolean, dark: Boolean, nothing: Boolean, monochrome: Boolean, pureBlack: Boolean) =
    selected && dark && !nothing && !monochrome && !pureBlack
}
