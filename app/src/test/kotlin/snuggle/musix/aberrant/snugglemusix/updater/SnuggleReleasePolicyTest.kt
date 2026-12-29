package snuggle.musix.aberrant.snugglemusix.updater

import org.junit.Assert.*
import org.junit.Test

class SnuggleReleasePolicyTest {
  @Test fun stableVersionsCompareNumerically() {
    assertTrue(SnuggleReleasePolicy.isNewer("v1.0.6", "1.0.5"))
    assertTrue(SnuggleReleasePolicy.isNewer("v1.0.10", "1.0.9"))
    assertFalse(SnuggleReleasePolicy.isNewer("v1.0.5", "1.0.5"))
    assertFalse(SnuggleReleasePolicy.isNewer("v1.0.4", "1.0.5"))
    assertFalse(SnuggleReleasePolicy.isNewer("nightly-r100", "1.0.5"))
    assertFalse(SnuggleReleasePolicy.isNewer("v1.0.6-beta", "1.0.5"))
    assertFalse(SnuggleReleasePolicy.isNewer("v999999999999.0.0", "1.0.5"))
  }
  @Test fun releaseUrlsCannotPointAtAnotherRepository() {
    val own = "https://github.com/prasanna172605/Snugle-Musix/releases/download/v1.0.6/"
    assertTrue(SnuggleReleasePolicy.isOwnApk("v1.0.6", own + "Snuggle-Musix-universal-gms-release.apk"))
    assertFalse(SnuggleReleasePolicy.isOwnApk("v1.0.6", own + "debug.apk"))
    assertFalse(SnuggleReleasePolicy.isOwnApk("v1.0.5", own + "release.apk"))
    assertFalse(SnuggleReleasePolicy.isOwnApk("v1.0.6", "https://github.com/EchoMusicApp/Echo-Music/releases/download/v1.0.6/release.apk"))
    assertFalse(SnuggleReleasePolicy.isOwnApk("v1.0.6", own + "release.exe"))
    assertEquals("https://github.com/prasanna172605/Snugle-Musix/releases/tag/v1.0.6", SnuggleReleasePolicy.tagPage("v1.0.6"))
    assertEquals(SnuggleReleasePolicy.LATEST_PAGE, SnuggleReleasePolicy.tagPage("../elsewhere"))
  }
}
