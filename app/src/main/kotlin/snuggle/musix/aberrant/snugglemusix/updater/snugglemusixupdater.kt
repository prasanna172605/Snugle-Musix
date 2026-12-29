package snuggle.musix.aberrant.snugglemusix.updater

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.work.WorkManager
import coil3.compose.AsyncImage
import snuggle.musix.aberrant.BuildConfig
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.ui.component.AnimatedActionButton
import snuggle.musix.aberrant.ui.component.ChangelogItem
import snuggle.musix.aberrant.ui.component.DefaultDialog
import snuggle.musix.aberrant.ui.component.ErrorSnackbar
import snuggle.musix.aberrant.ui.component.ExpressiveIconButton
import snuggle.musix.aberrant.ui.component.detachedItemShape
import snuggle.musix.aberrant.ui.component.endItemShape
import snuggle.musix.aberrant.ui.component.leadingItemShape
import snuggle.musix.aberrant.ui.component.middleItemShape
import snuggle.musix.aberrant.ui.component.parseMarkdown
import snuggle.musix.aberrant.ui.theme.NothingTextStyles
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing
import snuggle.musix.aberrant.ui.utils.parseMarkdownToSections
import snuggle.musix.aberrant.ui.utils.parseSimpleMarkdown
import snuggle.musix.aberrant.ui.utils.safeOpenUri
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.regex.Pattern
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ChangelogSection(val title: String, val items: List<String>)

sealed class EchoUpdateStatus {
  object Idle : EchoUpdateStatus()

  object Checking : EchoUpdateStatus()

  data class Available(
    val version: String,
    val changelog: List<ChangelogSection>,
    val size: String,
    val releaseDate: String,
    val description: String?,
    val imageUrl: String?,
    val apkUrl: String?,
  ) : EchoUpdateStatus()

  data class NoUpdate(val version: String) : EchoUpdateStatus()

  data class Error(val message: String) : EchoUpdateStatus()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdateScreen(navController: NavHostController) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var status by remember {
    mutableStateOf<EchoUpdateStatus>(EchoUpdateStatus.NoUpdate(BuildConfig.VERSION_NAME))
  }
  val snackbarHostState = remember { SnackbarHostState() }

  val currentVersion = BuildConfig.VERSION_NAME

  LaunchedEffect(Unit) {
    WorkManager.getInstance(context).cancelUniqueWork("update_download")
  }

  fun triggerUpdateCheck() {
    status = EchoUpdateStatus.Checking
    scope.launch {
      delay(1000L)
      checkForUpdate(
        context = context,
        onSuccess = { tag, isAvailable, changelog, size, date, description, imageUrl, apkUrl ->
          saveLastCheckedTime(
            context,
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy, h:mm a")),
          )
          saveUpdateAvailableState(context, isAvailable)
          status =
            if (isAvailable) {
              EchoUpdateStatus.Available(
                version = tag,
                changelog = changelog,
                size = size,
                releaseDate = date,
                description = description,
                imageUrl = imageUrl,
                apkUrl = apkUrl,
              )
            } else {
              EchoUpdateStatus.NoUpdate(tag)
            }
        },
        onError = {
          status = EchoUpdateStatus.Error(context.getString(R.string.cant_check_updates))
        },
      )
    }
  }

  LaunchedEffect(Unit) {
    triggerUpdateCheck()
  }

  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

  Scaffold(
    topBar = {
      LargeTopAppBar(
        title = {
          val titleText =
            if (status is EchoUpdateStatus.Available) {
              buildAnnotatedString {
                append(stringResource(R.string.new_update) + " ")
                withStyle(
                  SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  ),
                ) {
                  append((status as EchoUpdateStatus.Available).version)
                }
              }
            } else {
              AnnotatedString(stringResource(R.string.settings_check_updates_title))
            }
          Text(text = titleText, maxLines = 1)
        },
        navigationIcon = {
          Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
            ExpressiveIconButton(
              onClick = { navController.navigateUp() },
              painter = painterResource(R.drawable.arrow_back),
              contentDescription = stringResource(R.string.cancel),
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              contentColor = MaterialTheme.colorScheme.onSurface,
            )
          }
        },
        scrollBehavior = scrollBehavior,
        colors =
          TopAppBarDefaults.largeTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
    bottomBar = {
      Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .padding(WindowInsets.navigationBars.asPaddingValues())
              .padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          when (val currentStatus = status) {
            is EchoUpdateStatus.Idle,
            is EchoUpdateStatus.Checking,
            is EchoUpdateStatus.NoUpdate,
            is EchoUpdateStatus.Error -> {
              AnimatedActionButton(
                text = stringResource(R.string.check_for_update),
                onClick = { triggerUpdateCheck() },
                enabled = currentStatus !is EchoUpdateStatus.Checking,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            is EchoUpdateStatus.Available -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                AnimatedActionButton(
                  text = stringResource(R.string.later),
                  onClick = { navController.navigateUp() },
                  modifier = Modifier.weight(1f),
                  isOutlined = true,
                )
                AnimatedActionButton(
                  text = stringResource(R.string.update_available),
                  onClick = { context.safeOpenUri(SnuggleReleasePolicy.tagPage(currentStatus.version)) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }
    },
    snackbarHost = { ErrorSnackbar(hostState = snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
    modifier =
      Modifier.widthIn(max = 700.dp)
        .fillMaxSize()
        .nestedScroll(scrollBehavior.nestedScrollConnection),
  ) { padding ->
    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          val contentModifier =
            if (status is EchoUpdateStatus.Available) {
              Modifier.fillMaxWidth()
            } else {
              Modifier.fillParentMaxSize()
            }

          Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
            when (val currentStatus = status) {
              is EchoUpdateStatus.Checking -> {
                androidx.compose.material3.ContainedLoadingIndicator(
                  modifier = Modifier.size(64.dp),
                )
              }
              is EchoUpdateStatus.NoUpdate -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    painter = painterResource(R.drawable.deployed_app_update),
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(24.dp))
                  Text(
                    text = stringResource(R.string.on_latest_version),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = stringResource(R.string.current_version_v, currentStatus.version),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
              is EchoUpdateStatus.Error -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Icon(
                    painter = painterResource(R.drawable.error),
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = MaterialTheme.colorScheme.error,
                  )
                  Spacer(modifier = Modifier.height(24.dp))
                  Text(
                    text = currentStatus.message,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              is EchoUpdateStatus.Available -> {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                  Spacer(modifier = Modifier.height(12.dp))
                  Text(
                    text = stringResource(R.string.release_date_v, currentStatus.releaseDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = stringResource(R.string.update_size_v, currentStatus.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(24.dp))
                  if (!currentStatus.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                      model = currentStatus.imageUrl,
                      contentDescription = null,
                      modifier =
                        Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp)),
                      contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                  }
                  if (!currentStatus.description.isNullOrBlank()) {
                    val annotatedText = currentStatus.description.parseMarkdown()

                    ClickableText(
                      text = annotatedText,
                      onClick = { offset ->
                        annotatedText
                          .getStringAnnotations("URL", offset, offset)
                          .firstOrNull()
                          ?.let {
                            context.safeOpenUri(it.item)
                          }
                      },
                      style =
                        MaterialTheme.typography.bodyMedium.copy(
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          lineHeight = 20.sp,
                        ),
                      modifier = Modifier.padding(bottom = 24.dp),
                    )
                  }

                  currentStatus.changelog.forEach { section ->
                    Text(
                      text = section.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onBackground,
                      modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    )
                    section.items.forEachIndexed { index, item ->
                      val shape =
                        when {
                          section.items.size == 1 -> detachedItemShape()
                          index == 0 -> leadingItemShape()
                          index == section.items.size - 1 -> endItemShape()
                          else -> middleItemShape()
                        }
                      ChangelogItem(text = item, shape = shape)
                      if (index != section.items.size - 1) {
                        Spacer(modifier = Modifier.height(2.dp))
                      }
                    }
                  }

                  if (currentStatus.changelog.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(24.dp))
                  }

                }
              }
              else -> {}
            }
          }
        }
      }
    }
  }
}

const val PREFS_NAME = "settings"
const val KEY_AUTO_UPDATE_CHECK = "auto_update_check"
const val KEY_LAST_CHECKED_TIME = "last_checked_time"
const val KEY_BETA_UPDATES = "beta_updates"
const val KEY_UPDATE_AVAILABLE = "snuggle_update_available_v1"

fun getUpdateAvailableState(context: Context): Boolean {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getBoolean(KEY_UPDATE_AVAILABLE, false)
}

fun saveUpdateAvailableState(context: Context, available: Boolean) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putBoolean(KEY_UPDATE_AVAILABLE, available).apply()
}

fun getAutoUpdateCheckSetting(context: Context): Boolean {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getBoolean(KEY_AUTO_UPDATE_CHECK, true)
}

fun saveAutoUpdateCheckSetting(context: Context, enabled: Boolean) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putBoolean(KEY_AUTO_UPDATE_CHECK, enabled).apply()
}

const val KEY_UPDATE_NOTIFICATIONS = "update_notifications"

fun getUpdateNotificationsSetting(context: Context): Boolean {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getBoolean(KEY_UPDATE_NOTIFICATIONS, true)
}

fun saveUpdateNotificationsSetting(context: Context, enabled: Boolean) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putBoolean(KEY_UPDATE_NOTIFICATIONS, enabled).apply()
}

fun saveLastCheckedTime(context: Context, timestamp: String) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putString(KEY_LAST_CHECKED_TIME, timestamp).apply()
}

fun getLastCheckedTime(context: Context): String {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getString(KEY_LAST_CHECKED_TIME, "") ?: ""
}

fun getBetaUpdatesSetting(context: Context): Boolean {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getBoolean(KEY_BETA_UPDATES, false)
}

fun saveBetaUpdatesSetting(context: Context, enabled: Boolean) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putBoolean(KEY_BETA_UPDATES, enabled).apply()
}

private fun formatGitHubDate(githubDate: String): String =
  try {
    val githubFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
    val displayFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, h:mm a")
    val dateTime = LocalDateTime.parse(githubDate, githubFormatter)
    dateTime.format(displayFormatter)
  } catch (e: Exception) {
    githubDate
  }

fun isNewerVersion(latestVersion: String, currentVersion: String): Boolean =
  SnuggleReleasePolicy.isNewer(latestVersion, currentVersion)

suspend fun checkForUpdate(
  context: Context,
  onSuccess:
    (
      tag: String,
      isAvailable: Boolean,
      changelog: List<ChangelogSection>,
      size: String,
      date: String,
      description: String?,
      imageUrl: String?,
      apkUrl: String?,
    ) -> Unit,
  onError: () -> Unit,
) {
  withContext(Dispatchers.IO) {
    try {
      val json = openTimedStream(SnuggleReleasePolicy.LATEST_API).bufferedReader().use { it.readText() }
      val targetRelease = JSONObject(json)

      val currentVersion = BuildConfig.VERSION_NAME
      val targetTagName = targetRelease.getString("tag_name")
      val shouldShow =
        !targetRelease.optBoolean("draft") && !targetRelease.optBoolean("prerelease") &&
          isNewerVersion(targetTagName, currentVersion)

      if (shouldShow) {
        val tagWithPrefix = targetRelease.getString("tag_name")
        val displayTag = tagWithPrefix

        val changelogList = mutableListOf<ChangelogSection>()
        var description: String? = null
        var imageUrl: String? = null
        try {
          val changelogUrl =
            URL(
              "https://github.com/prasanna172605/Snugle-Musix/releases/download/$tagWithPrefix/changelog.json",
            )
          val changelogJson = openTimedStream(changelogUrl.toString()).bufferedReader().use { it.readText() }
          val changelogData = JSONObject(changelogJson)

          description = changelogData.optString("description").takeIf { it.isNotEmpty() }
          imageUrl = changelogData.optString("image").takeIf { it.isNotEmpty() }

          val changelogArray = changelogData.getJSONArray("changelog")
          for (j in 0 until changelogArray.length()) {
            val sectionObj = changelogArray.getJSONObject(j)
            val title = sectionObj.getString("title")
            val itemsArray = sectionObj.getJSONArray("items")
            val itemsList = mutableListOf<String>()
            for (k in 0 until itemsArray.length()) {
              itemsList.add(itemsArray.getString(k))
            }
            changelogList.add(ChangelogSection(title, itemsList))
          }
        } catch (e: Exception) {
          var body =
            targetRelease.optString("body", context.getString(R.string.no_changelog_available))

          val imageRegex = Regex("!\\[(.*?)\\]\\((.*?)\\)")
          val match = imageRegex.find(body)
          if (match != null) {
            imageUrl = match.groupValues[2]
            body = body.replace(match.value, "").trim()
          }
          val (parsedDesc, parsedSections) = parseMarkdownToSections(body)
          description = parsedDesc ?: body.takeIf { parsedSections.isEmpty() }
          changelogList.addAll(parsedSections)
        }

        val publishedAt = targetRelease.getString("published_at")
        val formattedReleaseDate = formatGitHubDate(publishedAt)
        val assets = targetRelease.getJSONArray("assets")

        var apkSizeInMB = ""
        var apkDownloadUrl = ""
        for (j in 0 until assets.length()) {
          val asset = assets.getJSONObject(j)
          val assetName = asset.getString("name")
          if (
            assetName.endsWith(".apk", ignoreCase = true) &&
              !assetName.lowercase().contains("debug") &&
              SnuggleReleasePolicy.isOwnApk(tagWithPrefix, asset.optString("browser_download_url"))
          ) {
            val apkSizeInBytes = asset.getLong("size")
            apkSizeInMB = String.format("%.1f", apkSizeInBytes / (1024.0 * 1024.0))
            apkDownloadUrl = asset.getString("browser_download_url")
            if (assetName.contains("universal", ignoreCase = true) &&
                assetName.contains("gms", ignoreCase = true)) break
          }
        }

        if (apkDownloadUrl.isNotEmpty()) {
          withContext(Dispatchers.Main) {
            onSuccess(
              displayTag,
              true,
              changelogList,
              apkSizeInMB,
              formattedReleaseDate,
              description,
              imageUrl,
              apkDownloadUrl,
            )
          }
          return@withContext
        }
      }

      withContext(Dispatchers.Main) {
        onSuccess(currentVersion, false, emptyList(), "", "", null, null, null)
      }
    } catch (e: Exception) {
      Log.e("UpdateCheck", "Error checking for updates: ${e.message}", e)
      withContext(Dispatchers.Main) { onError() }
    }
  }
}

const val KEY_LAST_SEEN_CHANGELOG_VERSION = "last_seen_changelog_version"

fun getLastSeenChangelogVersion(context: Context): String {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  return sharedPrefs.getString(KEY_LAST_SEEN_CHANGELOG_VERSION, "") ?: ""
}

fun saveLastSeenChangelogVersion(context: Context, version: String) {
  val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  sharedPrefs.edit().putString(KEY_LAST_SEEN_CHANGELOG_VERSION, version).apply()
}

data class WhatsNewInfo(
  val changelog: List<ChangelogSection>,
  val description: String?,
)

/**
 * URLConnection defaults both connect and read timeouts to 0 (infinite) — opening a stream without
 * setting them can hang this Dispatchers.IO call indefinitely on a stalled request.
 */
internal fun openTimedStream(url: String): java.io.InputStream =
  (URL(url).openConnection() as java.net.URLConnection)
    .apply {
      connectTimeout = 15_000
      readTimeout = 15_000
      setRequestProperty("User-Agent", "Snuggle-Musix-Updater")
    }
    .getInputStream()

/**
 * Looks up the release whose tag matches [currentVersion] (not necessarily the latest — the user
 * may be a version or two behind "latest" right after installing an update) and returns its
 * changelog, mirroring the parsing [checkForUpdate] does for the newest release.
 */
suspend fun fetchChangelogForVersion(currentVersion: String): WhatsNewInfo? =
  withContext(Dispatchers.IO) {
    try {
      val cleanCurrent = currentVersion.removePrefix("b").removePrefix("v").trim()
      val releasesJson =
        openTimedStream(SnuggleReleasePolicy.RELEASES_API)
          .bufferedReader()
          .use { it.readText() }
      val releases = JSONArray(releasesJson)

      var matchedRelease: JSONObject? = null
      for (i in 0 until releases.length()) {
        val release = releases.getJSONObject(i)
        val tagClean = release.getString("tag_name").removePrefix("b").removePrefix("v").trim()
        if (tagClean == cleanCurrent) {
          matchedRelease = release
          break
        }
      }
      val release = matchedRelease ?: return@withContext null
      val tag = release.getString("tag_name")

      val changelogList = mutableListOf<ChangelogSection>()
      var description: String? = null
      try {
        val changelogJson =
          openTimedStream(
              "https://github.com/prasanna172605/Snugle-Musix/releases/download/$tag/changelog.json",
            )
            .bufferedReader()
            .use { it.readText() }
        val changelogData = JSONObject(changelogJson)
        description = changelogData.optString("description").takeIf { it.isNotEmpty() }
        val changelogArray = changelogData.getJSONArray("changelog")
        for (j in 0 until changelogArray.length()) {
          val sectionObj = changelogArray.getJSONObject(j)
          val title = sectionObj.getString("title")
          val itemsArray = sectionObj.getJSONArray("items")
          val itemsList = mutableListOf<String>()
          for (k in 0 until itemsArray.length()) {
            itemsList.add(itemsArray.getString(k))
          }
          changelogList.add(ChangelogSection(title, itemsList))
        }
      } catch (e: Exception) {
        var body = release.optString("body", "")
        val imageRegex = Regex("!\\[(.*?)\\]\\((.*?)\\)")
        imageRegex.find(body)?.let { match -> body = body.replace(match.value, "").trim() }
        val (parsedDesc, parsedSections) = parseMarkdownToSections(body)
        description = parsedDesc ?: body.takeIf { parsedSections.isEmpty() }
        changelogList.addAll(parsedSections)
      }

      if (changelogList.isEmpty() && description.isNullOrBlank()) return@withContext null
      WhatsNewInfo(changelogList, description)
    } catch (e: Exception) {
      Log.e("WhatsNew", "Failed to fetch changelog for version $currentVersion: ${e.message}", e)
      null
    }
  }

@Composable
fun WhatsNewDialog(
  version: String,
  info: WhatsNewInfo,
  onDismiss: () -> Unit,
) {
  val isNothing = MaterialTheme.isNothingTheme
  val nothing = MaterialTheme.nothing
  val colors = MaterialTheme.colorScheme
  val accent = if (isNothing) nothing.textPrimary else colors.primary
  val foreground = if (isNothing) nothing.textPrimary else colors.onSurface
  val secondary = if (isNothing) nothing.textSecondary else colors.onSurfaceVariant
  val headerColor = if (isNothing) nothing.surface2 else colors.surfaceContainer
  val rowColor = if (isNothing) nothing.surface1 else colors.surfaceContainerHigh
  val listColor = if (isNothing) nothing.canvas else colors.surfaceContainerLow
  val badgeColor = if (isNothing) nothing.textPrimary else colors.primaryContainer
  val badgeText = if (isNothing) nothing.canvas else colors.onPrimaryContainer
  val blockShape = RoundedCornerShape(20.dp)
  val cleanVersion = version.removePrefix("b").removePrefix("v")
  val (effectiveDescription, effectiveSections) =
    remember(info) {
      if (info.changelog.isNotEmpty()) {
        Pair(info.description?.takeIf { it.isNotBlank() }, info.changelog)
      } else if (!info.description.isNullOrBlank()) {
        val parsed = parseMarkdownToSections(info.description)
        Pair(parsed.first ?: info.description.takeIf { parsed.second.isEmpty() }, parsed.second)
      } else {
        Pair(null, emptyList())
      }
    }

  DefaultDialog(
    onDismiss = onDismiss,
    modifier = Modifier.widthIn(max = 420.dp),
    buttons = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = if (isNothing) CircleShape else RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isNothing) nothing.textPrimary else colors.primary,
          contentColor = if (isNothing) nothing.canvas else colors.onPrimary,
        ),
      ) {
        Text(stringResource(android.R.string.ok), fontWeight = FontWeight.SemiBold)
      }
    },
  ) {
    // Keep the scrollable header and release notes together, so long descriptions and large
    // accessibility text cannot push the acknowledgement button off-screen.
    LazyColumn(
      modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).weight(1f, fill = false),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "heading") {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = blockShape,
          color = headerColor,
          contentColor = foreground,
          border = if (isNothing) BorderStroke(1.dp, nothing.border) else null,
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Surface(shape = CircleShape, color = badgeColor, contentColor = badgeText) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(painterResource(R.drawable.new_release), null, Modifier.size(16.dp))
                  Text("v$cleanVersion", style = MaterialTheme.typography.labelMedium)
                }
              }
              ExpressiveIconButton(
                onClick = onDismiss,
                painter = painterResource(R.drawable.close),
                contentDescription = stringResource(android.R.string.cancel),
                containerColor = rowColor,
                contentColor = foreground,
              )
            }
            Text(
              text = stringResource(R.string.whats_new_title, cleanVersion),
              style = if (isNothing) NothingTextStyles.screenTitle else MaterialTheme.typography.titleLarge,
              color = foreground,
              fontWeight = FontWeight.Bold,
            )
            effectiveDescription?.let {
              Text(
                text = parseSimpleMarkdown(it, accent),
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
              )
            }
          }
        }
      }

      effectiveSections.forEachIndexed { sectionIndex, section ->
        if (section.title.isNotBlank() || section.items.isNotEmpty()) {
          item(key = "section_$sectionIndex") {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = blockShape,
              color = listColor,
              contentColor = foreground,
              border = if (isNothing) BorderStroke(1.dp, nothing.border) else null,
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                if (section.title.isNotBlank()) {
                  Text(
                    text = if (isNothing) section.title.uppercase() else section.title,
                    style = if (isNothing) NothingTextStyles.monoBadge else MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(6.dp),
                  )
                  Spacer(Modifier.height(4.dp))
                }
                section.items.forEachIndexed { index, change ->
                  val shape = when {
                    section.items.size == 1 -> detachedItemShape()
                    index == 0 -> leadingItemShape()
                    index == section.items.lastIndex -> endItemShape()
                    else -> middleItemShape()
                  }
                  Surface(shape = shape, color = rowColor, contentColor = foreground) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.Top,
                    ) {
                      Box(
                        Modifier.padding(top = 7.dp).size(6.dp)
                          .background(if (isNothing) nothing.accentRed else accent, CircleShape),
                      )
                      Text(
                        text = parseSimpleMarkdown(change.trim(), accent),
                        style = MaterialTheme.typography.bodyMedium,
                        color = foreground,
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

fun String.extractUrls(): List<Pair<IntRange, String>> {
  val urlPattern =
    Pattern.compile("(?:^|[\\s])((https?://|www\\.|pic\\.)[\\w-]+(\\.[\\w-]+)+([/?].*)?)")
  val matcher = urlPattern.matcher(this)
  val urlList = mutableListOf<Pair<IntRange, String>>()

  while (matcher.find()) {
    val url = matcher.group(1)?.trim() ?: continue
    val range = IntRange(matcher.start(1), matcher.end(1) - 1)

    val fullUrl = if (url.startsWith("http")) url else "https://$url"
    urlList.add(range to fullUrl)
  }

  return urlList
}
