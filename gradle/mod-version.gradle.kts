// Replaces GTNHGradle's GitVersionModule (gtnh.modules.gitVersion = false): same version format, but only
// x.y.z[-suffix] tags and simple v-prefixed tags (v1, v2, ...) count, so companion tags
// (moltenvk-v*, tracy-v*, ...) on master never become the mod version. This fork versions
// releases with plain tags like v1 (not v1.0.0), but the internal mod version follows the
// upstream X.Y.Z convention: tag v36 becomes 36.0.0 (v1.2 -> 1.2.0), both for the git
// describe path and for the VERSION environment variable the release workflow passes.

fun git(vararg args: String): String? = try {
    val exec = providers.exec {
        commandLine("git", *args)
        workingDir = rootDir
        isIgnoreExitValue = true
    }
    if (exec.result.get().exitValue == 0) exec.standardOutput.asText.get().trim() else null
} catch (e: Exception) {
    null
}

// Fork-style plain tag -> upstream-style internal version: v36 -> 36.0.0, v1.2 -> 1.2.0.
// Anything that is not exactly a v-prefixed numeric tag passes through unchanged.
fun normalizeForkVersion(version: String): String {
    val match = Regex("^v([0-9]+(?:\\.[0-9]+)*)$").matchEntire(version) ?: return version
    val parts = match.groupValues[1].split(".").toMutableList()
    while (parts.size < 3) parts.add("0")
    return parts.joinToString(".")
}

fun gitVersion(): String {
    // Fork-style plain tags first (v1, v2, ...): companion tags start with the companion
    // name (moltenvk-v*, tracy-v*, kosmickrisp-v*), so the v[0-9]* pattern cannot match them.
    val vDescribed = git("describe", "--tags", "--long", "--first-parent", "--abbrev=7", "--match=v[0-9]*", "HEAD")
    val vMatch = vDescribed?.let { Regex("(v[0-9]+(?:\\.[0-9]+)*)-([0-9]+)-g[0-9a-f]+").matchEntire(it) }
    val described = if (vMatch != null) vDescribed else git("describe", "--tags", "--long", "--first-parent", "--abbrev=7", "--match=[0-9]*.[0-9]*.[0-9]*", "HEAD")
    val match = described?.let { Regex("(.*)-([0-9]+)-g[0-9a-f]+").matchEntire(it) }
    val tag = match?.groupValues?.get(1)?.let(::normalizeForkVersion)
    val distance = match?.groupValues?.get(2)?.toInt() ?: 0
    val hash = git("rev-parse", "HEAD")?.take(10)?.ifEmpty { null }
    val base = tag ?: hash
    if (base == null) {
        logger.error("No git repository found; set the VERSION environment variable to version this build.")
        return "NO-GIT-TAG-SET"
    }
    val dirty = !git("status", "--porcelain").isNullOrEmpty()
    val branch = (git("branch", "--show-current")?.ifEmpty { null } ?: System.getenv("GIT_BRANCH") ?: "git")
        .removePrefix("origin/")
        .replace(Regex("[^a-zA-Z0-9-]+"), "-")
    return when {
        distance > 0 -> "$base-$branch.$distance+$hash${if (dirty) "-dirty" else ""}"
        dirty -> "$base-$branch+$hash-dirty"
        else -> base
    }
}

extra["modVersion"] = providers.environmentVariable("VERSION").orNull?.let(::normalizeForkVersion) ?: gitVersion()
