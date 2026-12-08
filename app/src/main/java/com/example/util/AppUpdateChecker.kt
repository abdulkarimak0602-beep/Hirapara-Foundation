package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

data class RemoteAppVersion(
  val versionCode: Int,
  val versionName: String,
  val downloadUrl: String,
  val releaseNotes: String = "",
  val forceUpdate: Boolean = false,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(val remote: RemoteAppVersion) : UpdateCheckResult
  data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
  data object NotConfigured : UpdateCheckResult
  data class Error(val message: String) : UpdateCheckResult
}

data class FeedTarget(
  val url: String,
  val isGitHubApi: Boolean,
  val fallbackPageUrl: String = "",
)

object AppUpdateChecker {

  private val githubRepoUrlRegex =
    Regex("^(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\\.git)?(?:/tree/([A-Za-z0-9_./-]+))?(?:/.*)?$")
  private val githubBlobVersionRegex =
    Regex("^(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)/blob/([A-Za-z0-9_.-]+)/(.+)$")
  private val githubSlugWithTreeRegex =
    Regex("^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\\.git)?(?:/tree/([A-Za-z0-9_./-]+))?/?$")

  fun normalizeFeedTargets(sourceInput: String): List<FeedTarget> {
    val trimmed = sourceInput.trim().removeSuffix("/")
    if (trimmed.isEmpty()) return emptyList()

    githubBlobVersionRegex.matchEntire(trimmed)?.let { blob ->
      val (owner, repo, branch, filePath) = blob.destructured
      val releasesPage = "https://github.com/$owner/$repo/releases/latest"
      return listOf(
        FeedTarget(
          url = "https://raw.githubusercontent.com/$owner/$repo/$branch/$filePath",
          isGitHubApi = false,
          fallbackPageUrl = releasesPage,
        ),
        FeedTarget(
          url = "https://api.github.com/repos/$owner/$repo/releases/latest",
          isGitHubApi = true,
          fallbackPageUrl = releasesPage,
        ),
      )
    }

    val urlMatch = githubRepoUrlRegex.matchEntire(trimmed)
    val slugMatch = githubSlugWithTreeRegex.matchEntire(trimmed)
    val ownerRepoBranch: Triple<String, String, String?>? =
      when {
        urlMatch != null ->
          Triple(
            urlMatch.groupValues[1],
            urlMatch.groupValues[2],
            urlMatch.groupValues[3].takeIf { it.isNotBlank() },
          )
        slugMatch != null ->
          Triple(
            slugMatch.groupValues[1],
            slugMatch.groupValues[2],
            slugMatch.groupValues[3].takeIf { it.isNotBlank() },
          )
        else -> null
      }

    if (ownerRepoBranch != null) {
      val (owner, repo, customBranch) = ownerRepoBranch
      val releasesPage = "https://github.com/$owner/$repo/releases/latest"
      val branches = buildList {
        if (!customBranch.isNullOrBlank()) add(customBranch)
        if ("main" !in this) add("main")
        if ("master" !in this) add("master")
      }
      return buildList {
        add(
          FeedTarget(
            url = "https://api.github.com/repos/$owner/$repo/releases/latest",
            isGitHubApi = true,
            fallbackPageUrl = releasesPage,
          )
        )
        for (branch in branches) {
          add(
            FeedTarget(
              url = "https://raw.githubusercontent.com/$owner/$repo/$branch/version.json",
              isGitHubApi = false,
              fallbackPageUrl = releasesPage,
            )
          )
        }
      }
    }

    if (trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)) {
      return listOf(
        FeedTarget(
          url = trimmed,
          isGitHubApi = trimmed.contains("api.github.com/repos/", ignoreCase = true),
          fallbackPageUrl = trimmed,
        )
      )
    }

    return emptyList()
  }

  fun parseVersionJson(jsonText: String, fallbackUrl: String = ""): RemoteAppVersion? {
    return runCatching {
      val obj = JSONObject(jsonText)
      val code = obj.optInt("versionCode", 0)
      val name = obj.optString("versionName", "").trim().removePrefix("v").removePrefix("V")
      val downloadUrl = obj.optString("downloadUrl", "").trim().ifEmpty { fallbackUrl }
      val releaseNotes = obj.optString("releaseNotes", "").trim()
      val forceUpdate = obj.optBoolean("forceUpdate", false)
      if ((code <= 0 && name.isBlank()) || downloadUrl.isBlank()) {
        null
      } else {
        RemoteAppVersion(
          versionCode = code,
          versionName = name.ifBlank { code.toString() },
          downloadUrl = downloadUrl,
          releaseNotes = releaseNotes,
          forceUpdate = forceUpdate,
        )
      }
    }.getOrNull()
  }

  fun parseGitHubReleaseJson(jsonText: String, fallbackUrl: String = ""): RemoteAppVersion? {
    return runCatching {
      val obj = JSONObject(jsonText)
      val rawTag = obj.optString("tag_name", "").trim()
      val rawTitle = obj.optString("name", "").trim()
      val versionName =
        rawTag.removePrefix("v").removePrefix("V").ifBlank {
          rawTitle.removePrefix("v").removePrefix("V")
        }
      if (versionName.isBlank()) return@runCatching null

      var downloadUrl = ""
      val assets = obj.optJSONArray("assets")
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val assetUrl = asset.optString("browser_download_url", "").trim()
          if (assetUrl.endsWith(".apk", ignoreCase = true)) {
            downloadUrl = assetUrl
            break
          }
        }
      }
      if (downloadUrl.isBlank()) {
        downloadUrl = obj.optString("html_url", "").trim().ifEmpty { fallbackUrl }
      }
      if (downloadUrl.isBlank()) return@runCatching null

      val body = obj.optString("body", "").trim()
      val codeMatch = Regex("(?:versionCode|build)\\s*[:=#]?\\s*(\\d+)", RegexOption.IGNORE_CASE)
        .find("$rawTag $rawTitle $body")
      val versionCode = codeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

      RemoteAppVersion(
        versionCode = versionCode,
        versionName = versionName,
        downloadUrl = downloadUrl,
        releaseNotes = body,
        forceUpdate = false,
      )
    }.getOrNull()
  }

  fun compareVersionNames(remoteName: String, currentName: String): Int {
    val remoteParts = extractVersionParts(remoteName)
    val currentParts = extractVersionParts(currentName)
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    if (maxLen == 0) return 0
    for (i in 0 until maxLen) {
      val r = remoteParts.getOrElse(i) { 0 }
      val c = currentParts.getOrElse(i) { 0 }
      if (r != c) return r.compareTo(c)
    }
    return 0
  }

  private fun extractVersionParts(versionName: String): List<Int> =
    Regex("\\d+").findAll(versionName).mapNotNull { it.value.toIntOrNull() }.toList()

  fun isUpdateAvailable(
    currentVersionCode: Int,
    currentVersionName: String,
    remote: RemoteAppVersion,
  ): Boolean {
    if (remote.versionCode > currentVersionCode) return true
    if (remote.versionCode in 1 until currentVersionCode) return false
    return compareVersionNames(remote.versionName, currentVersionName) > 0
  }

  fun checkForUpdate(
    sourceInput: String,
    currentVersionCode: Int,
    currentVersionName: String,
  ): UpdateCheckResult {
    val targets = normalizeFeedTargets(sourceInput)
    if (targets.isEmpty()) return UpdateCheckResult.NotConfigured

    var anySuccess = false
    var bestUpdate: RemoteAppVersion? = null
    var lastError: String? = null

    for (target in targets) {
      val fetchResult = fetchText(target.url, isGitHubApi = target.isGitHubApi)
      fetchResult.fold(
        onSuccess = { body ->
          val parsed =
            if (target.isGitHubApi) {
              parseGitHubReleaseJson(body, target.fallbackPageUrl)
            } else {
              parseVersionJson(body, target.fallbackPageUrl)
            }
          if (parsed != null) {
            anySuccess = true
            if (isUpdateAvailable(currentVersionCode, currentVersionName, parsed)) {
              if (
                bestUpdate == null ||
                parsed.downloadUrl.endsWith(".apk", ignoreCase = true) ||
                parsed.versionCode > bestUpdate!!.versionCode
              ) {
                bestUpdate = parsed
              }
            }
          }
        },
        onFailure = { err ->
          lastError = err.localizedMessage ?: "নেটওয়ার্ক ত্রুটি"
        },
      )
      if (bestUpdate != null && bestUpdate!!.downloadUrl.endsWith(".apk", ignoreCase = true)) {
        break
      }
    }

    return when {
      bestUpdate != null -> UpdateCheckResult.UpdateAvailable(bestUpdate!!)
      anySuccess -> UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode)
      else -> UpdateCheckResult.Error(lastError ?: "আপডেট সার্ভারের সাথে সংযোগ করা যায়নি।")
    }
  }

  private fun fetchText(urlString: String, isGitHubApi: Boolean): Result<String> {
    return runCatching {
      val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 5000
        readTimeout = 5000
        setRequestProperty("Accept", if (isGitHubApi) "application/vnd.github+json" else "application/json")
        setRequestProperty("User-Agent", "Hirapara-Android-App")
      }
      try {
        val code = connection.responseCode
        if (code !in 200..299) {
          throw IllegalStateException("HTTP $code")
        }
        connection.inputStream.bufferedReader().use { it.readText() }
      } finally {
        connection.disconnect()
      }
    }
  }

  fun openUpdateUrl(context: Context, url: String): Boolean {
    val clean = url.trim()
    if (clean.isEmpty()) return false
    return runCatching {
      val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }
}
