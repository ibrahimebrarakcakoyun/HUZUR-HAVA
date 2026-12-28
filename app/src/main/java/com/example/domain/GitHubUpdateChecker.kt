package com.example.domain

import com.example.data.GitHubReleaseDto

data class GitHubRepoRef(
  val owner: String,
  val repo: String,
) {
  val slug: String
    get() = "$owner/$repo"

  val webUrl: String
    get() = "https://github.com/$owner/$repo"

  val releasesWebUrl: String
    get() = "https://github.com/$owner/$repo/releases"
}

data class GitHubReleaseInfo(
  val tagName: String,
  val title: String,
  val releaseUrl: String,
  val notes: String,
  val publishedAt: String,
  val apkAssetName: String,
  val apkDownloadUrl: String,
  val isNewerThanCurrent: Boolean,
)

object GitHubUpdateChecker {
  /**
   * Default repository URL for release checks.
   */
  const val DEFAULT_REPO_URL: String = "https://github.com/ibrahimebrarakcakoyun/HUZUR-HAVA"

  private val SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]+$")

  fun parseRepoRef(rawInput: String): GitHubRepoRef? {
    val trimmed = rawInput.trim()
      .removePrefix("https://")
      .removePrefix("http://")
      .removePrefix("www.")
      .removePrefix("github.com/")
      .trim('/')
      .removeSuffix(".git")

    if (trimmed.isBlank()) return null

    val parts = trimmed.split('/').filter { it.isNotBlank() }
    if (parts.size < 2) return null

    val owner = parts[0].trim()
    val repo = parts[1].trim().removeSuffix(".git")
    if (owner.isBlank() || repo.isBlank()) return null
    if (!SEGMENT_REGEX.matches(owner) || !SEGMENT_REGEX.matches(repo)) return null
    if (owner == "." || owner == ".." || repo == "." || repo == "..") return null

    return GitHubRepoRef(owner = owner, repo = repo)
  }

  fun normalizeRepoUrl(rawInput: String): String {
    val ref = parseRepoRef(rawInput) ?: return rawInput.trim()
    return ref.webUrl
  }

  fun extractNumericVersionParts(rawVersion: String): List<Int> {
    val cleaned = rawVersion.trim()
      .removePrefix("refs/tags/")
      .removePrefix("v")
      .removePrefix("V")
      .substringBefore('-')
      .substringBefore('+')
      .trim()

    if (cleaned.isBlank()) return emptyList()

    val numericParts = cleaned.split('.')
      .mapNotNull { segment ->
        segment.takeWhile { it.isDigit() }.toIntOrNull()
      }
    return numericParts
  }

  fun compareVersions(candidateVersion: String, currentVersion: String): Int {
    val candidate = extractNumericVersionParts(candidateVersion)
    val current = extractNumericVersionParts(currentVersion)
    if (candidate.isEmpty() || current.isEmpty()) return 0

    val maxLen = maxOf(candidate.size, current.size)
    for (i in 0 until maxLen) {
      val a = candidate.getOrElse(i) { 0 }
      val b = current.getOrElse(i) { 0 }
      if (a != b) return a.compareTo(b)
    }
    return 0
  }

  fun isNewerVersion(candidateTag: String, currentVersion: String): Boolean {
    return compareVersions(candidateTag, currentVersion) > 0
  }

  fun toSafeHttpsUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    return if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else null
  }

  fun mapReleaseDto(
    dto: GitHubReleaseDto,
    repoRef: GitHubRepoRef,
    currentVersion: String,
  ): GitHubReleaseInfo {
    val apkAsset = dto.assets.firstOrNull {
      it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.startsWith("https://")
    }
    val safeReleaseUrl = toSafeHttpsUrl(dto.htmlUrl) ?: repoRef.releasesWebUrl
    val safeAssetUrl = apkAsset?.browserDownloadUrl?.let(::toSafeHttpsUrl).orEmpty()
    val cleanNotes = dto.body.orEmpty().trim()
    val title = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName

    return GitHubReleaseInfo(
      tagName = dto.tagName.trim(),
      title = title.trim(),
      releaseUrl = safeReleaseUrl,
      notes = cleanNotes,
      publishedAt = dto.publishedAt.orEmpty().trim(),
      apkAssetName = apkAsset?.name.orEmpty(),
      apkDownloadUrl = safeAssetUrl,
      isNewerThanCurrent = isNewerVersion(dto.tagName, currentVersion),
    )
  }
}
