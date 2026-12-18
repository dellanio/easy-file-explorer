package com.dellanio.easyfileexplorer.util

/**
 * A path as people read it: the volume's name instead of "/storage/emulated/0", folders joined by " › ",
 * and an app's media folder ("Android/media/com.whatsapp") left out so its own folders show.
 * [roots] pairs each volume root with its name; a path on no known volume is returned unchanged.
 */
fun humanPath(path: String, roots: List<Pair<String, String>>): String {
    val p = path.replace('\\', '/').trimEnd('/')
    val (root, name) = roots.map { (r, n) -> r.replace('\\', '/').trimEnd('/') to n }
        .filter { (r, _) -> p == r || p.startsWith("$r/") }.maxByOrNull { it.first.length } ?: return path
    var parts = p.removePrefix(root).split('/').filter { it.isNotEmpty() }
    if (parts.size >= 3 && parts[0] == "Android" && parts[1] == "media") parts = parts.drop(3)
    return (listOf(name) + parts).joinToString(" › ")
}
