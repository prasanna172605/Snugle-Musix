package com.snuggle.shared.backup

import com.snuggle.shared.constants.ArtistNameAliasesJsonKey
import com.snuggle.shared.settings.ArtistNameAliases
import com.snuggle.shared.settings.PortableSetting
import com.snuggle.shared.settings.PortableSettings
import com.snuggle.shared.settings.SettingType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

fun PortableSettings?.withLegacyArtistNameAliases(serialized: String): PortableSettings {
    val aliases = ArtistNameAliases.deserialize(serialized)
    val settings = this ?: PortableSettings(entries = emptyList())
    return settings.copy(
        entries =
            settings.entries.filterNot { it.key == ArtistNameAliasesJsonKey } +
                PortableSetting(ArtistNameAliasesJsonKey, SettingType.STRING, Json.encodeToString(aliases)),
    )
}
