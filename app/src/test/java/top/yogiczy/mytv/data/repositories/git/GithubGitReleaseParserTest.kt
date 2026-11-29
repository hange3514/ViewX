package top.yogiczy.mytv.data.repositories.git

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import top.yogiczy.mytv.data.repositories.git.parser.GithubGitReleaseParser
import top.yogiczy.mytv.data.utils.Constants

class GithubGitReleaseParserTest {
    @Test
    fun selectsApkAndReadsPublishedDigest() = runBlocking {
        val sha256 = "a".repeat(64)
        val release = GithubGitReleaseParser().parse(
            """
            {
              "tag_name": "v3.2.2",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.test/notes.txt"},
                {
                  "name": "ViewX-v3.2.2.APK",
                  "browser_download_url": "https://example.test/ViewX-v3.2.2.APK",
                  "digest": "sha256:$sha256"
                }
              ]
            }
            """.trimIndent()
        )

        assertEquals("3.2.2", release.version)
        assertEquals(Constants.GITHUB_PROXY + "https://example.test/ViewX-v3.2.2.APK", release.downloadUrl)
        assertEquals(sha256, release.sha256)
    }

    @Test
    fun releaseWithoutDigestStillProvidesDownload() = runBlocking {
        val release = GithubGitReleaseParser().parse(
            """{"tag_name":"v3.1.1","assets":[{"name":"ViewX.apk","browser_download_url":"https://example.test/ViewX.apk"}]}"""
        )

        assertNull(release.sha256)
        assertEquals(Constants.GITHUB_PROXY + "https://example.test/ViewX.apk", release.downloadUrl)
    }
}
