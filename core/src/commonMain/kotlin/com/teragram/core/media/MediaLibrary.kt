package com.teragram.core.media

import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node

/** A show made of episode files found anywhere in the Drive (MED-6, MED-7). */
data class Show(val title: String, val seasons: Map<Int, List<ShowEpisode>>) {
    val episodes: List<ShowEpisode> get() = seasons.toSortedMap().values.flatten()
    val count: Int get() = episodes.size
    /** The episode to play next: the first unfinished one after the latest watched, else the first. */
    val upNext: ShowEpisode
        get() {
            val all = episodes
            val lastWatched = all.indexOfLast { it.node.positionAt > 0 }
            if (lastWatched < 0) return all.first()
            val current = all[lastWatched]
            return if (MediaLibrary.isFinished(current.node) && lastWatched + 1 < all.size) all[lastWatched + 1] else current
        }
}

data class ShowEpisode(val node: Node, val episode: Episode)

/** Everything the Media view shows, derived from the Drive (pure; recomputed when the Drive changes). */
data class MediaLibrary(
    val videos: List<Node>,
    val continueWatching: List<Node>,
    val recentlyAdded: List<Node>,
    val shows: List<Show>,
    val films: List<Node>,
    val photos: List<Node>,
) {
    /** The next episode after [node] in the same show, for autoplay (MED-7). */
    fun nextEpisode(node: Node): Node? {
        for (show in shows) {
            val eps = show.episodes
            val i = eps.indexOfFirst { it.node.id == node.id }
            if (i >= 0) return eps.getOrNull(i + 1)?.node
        }
        return null
    }

    companion object {
        /** Under a minute in, or within the last 2 minutes (or 5 %), doesn't count as "in progress". */
        fun isInProgress(n: Node): Boolean = n.positionMs > 60_000 && !isFinished(n)

        fun isFinished(n: Node): Boolean =
            n.durationMs > 0 && n.positionMs >= minOf(n.durationMs - 120_000, (n.durationMs * 0.95).toLong())

        /** Photos outside the folders the user hid from Photos in Settings (D-044). */
        fun shownPhotos(state: DriveState, photos: List<Node>, hidden: Collection<String>): List<Node> =
            if (hidden.isEmpty()) photos else photos.filter { p -> hidden.none { state.isAncestorOrSelf(it, p.id) } }

        fun from(state: DriveState): MediaLibrary {
            val live = state.nodes.values.filter { !it.folder && it.id != DriveState.ROOT && !state.isTrashed(it.id) }
            // Only folders in the library (the Movies channel and channels added to it, D-040).
            val videos = live.filter { FileKinds.of(it.name, it.mime) == FileKind.Video && state.inLibrary(it.id) }
            val photos = live.filter { FileKinds.of(it.name, it.mime) == FileKind.Image && FileKinds.previewable(it.name, it.mime) }
                .sortedByDescending { it.addedAt }
            val parsed = videos.associateWith { EpisodeParser.parse(it.name) }
            val shows = parsed.entries.filter { it.value != null }
                .groupBy { it.value!!.show.lowercase() }
                .map { (_, entries) ->
                    val title = entries.first().value!!.show
                    val seasons = entries.map { ShowEpisode(it.key, it.value!!) }
                        .groupBy { it.episode.season }
                        .mapValues { (_, eps) -> eps.sortedWith(compareBy({ it.episode.episode }, { it.node.name })) }
                    Show(title, seasons)
                }
                .sortedBy { it.title.lowercase() }
            return MediaLibrary(
                videos = videos.sortedBy { it.name.lowercase() },
                continueWatching = videos.filter(::isInProgress).sortedByDescending { it.positionAt },
                recentlyAdded = videos.sortedByDescending { it.addedAt }.take(30),
                shows = shows,
                films = parsed.filter { it.value == null }.keys.sortedBy { EpisodeParser.filmTitle(it.name).lowercase() },
                photos = photos,
            )
        }
    }
}
