package snuggle.musix.aberrant.snugglemusix.updater

/** Snuggle releases are independent of upstream projects and their version numbers. */
object SnuggleReleasePolicy {
  const val REPOSITORY = "prasanna172605/Snugle-Musix"
  const val RELEASES_API = "https://api.github.com/repos/$REPOSITORY/releases"
  const val LATEST_API = "$RELEASES_API/latest"
  const val RELEASES_PAGE = "https://github.com/$REPOSITORY/releases"
  const val LATEST_PAGE = "$RELEASES_PAGE/latest"
  const val COMMITS_API = "https://api.github.com/repos/$REPOSITORY/commits?sha=main&per_page=50"

  private val stableTag = Regex("^v?(\\d+)\\.(\\d+)\\.(\\d+)$", RegexOption.IGNORE_CASE)
  private fun version(tag: String): List<Int>? =
    stableTag.matchEntire(tag.trim())?.groupValues?.drop(1)?.map { it.toIntOrNull() ?: return null }

  fun isStable(tag: String): Boolean = version(tag) != null

  fun isNewer(latest: String, installed: String): Boolean {
    val candidate = version(latest) ?: return false
    val current = version(installed) ?: return false
    for (i in candidate.indices) {
      if (candidate[i] != current[i]) return candidate[i] > current[i]
    }
    return false
  }

  fun tagPage(tag: String): String =
    if (isStable(tag)) "$RELEASES_PAGE/tag/${tag.trim()}" else LATEST_PAGE

  fun isOwnApk(tag: String, url: String): Boolean {
    if (!isStable(tag)) return false
    val prefix = "$RELEASES_PAGE/download/${tag.trim()}/"
    if (!url.startsWith(prefix)) return false
    val name = url.removePrefix(prefix)
    return name.matches(Regex("[A-Za-z0-9._%-]+[.]apk", RegexOption.IGNORE_CASE)) &&
      !name.contains("debug", ignoreCase = true)
  }
}
