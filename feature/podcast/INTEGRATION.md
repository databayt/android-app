# Podcast («الإذاعة») — lines for the shell

The module is self-contained: `settings.gradle.kts` includes `:feature:podcast` and `app/build.gradle.kts`
depends on it (both already added, additive). Hilt picks up `PodcastModule`/`PodcastBindings`, and the
manifest merge brings in `PodcastPlaybackService` (`mediaPlayback`) plus the foreground-service permissions.
What is left are the dirty shell files, which were not touched.

## 1. `app/src/main/java/org/hogwarts/android/navigation/hogwarts-nav-host.kt`

Imports:

```kotlin
import org.hogwarts.android.feature.podcast.navigation.PodcastHome
import org.hogwarts.android.feature.podcast.navigation.PodcastLibrary
import org.hogwarts.android.feature.podcast.navigation.PodcastPlayer
import org.hogwarts.android.feature.podcast.navigation.PodcastShow
import org.hogwarts.android.feature.podcast.navigation.podcastGraph
```

Inside the `NavHost { … }` block, next to `announcementsGraph(…)`:

```kotlin
        // Podcast / school radio (home, library, show, full player)
        podcastGraph(
            onOpenShow = { showId -> navController.navigate(PodcastShow(showId)) },
            onOpenLibrary = { navController.navigate(PodcastLibrary) },
            onOpenPlayer = { episodeId -> navController.navigate(PodcastPlayer(episodeId)) { launchSingleTop = true } },
            onBack = { navController.popBackStack() },
        )
```

## 2. `app/src/main/java/org/hogwarts/android/shell/href-router.kt`

Imports:

```kotlin
import org.hogwarts.android.feature.podcast.navigation.PodcastLibrary
import org.hogwarts.android.feature.podcast.navigation.PodcastPlayer
import org.hogwarts.android.feature.podcast.navigation.PodcastShow
```

In `routeForHref`, in the first `when (path)` block, add `"/podcast/library" -> return PodcastLibrary`
(`/podcast` itself resolves through `platformNav` + `nativeRoute`, step 3).

In `nestedRoute`, before `if (segments.size != 2) return null`:

```kotlin
    // The push `podcast_episode` carries deep_link `/podcast/episode/<id>` (PushDeepLink already passes it through).
    if (segments.size == 3 && segments[0] == "podcast" && segments[1] == "episode") {
        return PodcastPlayer(segments[2])
    }
```

In the two-segment `when (section)`:

```kotlin
        "podcast" -> if (page in PODCAST_WEB_PAGES) null else PodcastShow(page)
```

and next to the other web-page sets: `private val PODCAST_WEB_PAGES = setOf("library", "manage", "episode")`
(`library` is matched earlier; `manage` is the admin upload page and stays on the web).

## 3. Menu entry «الإذاعة» — `shell/platform-nav.kt` and `shell/app-shell.kt`

```kotlin
// platform-nav.kt, in platformNav (every school role may listen):
PlatformNavItem("podcast", R.string.menu_podcast, "/podcast", ALL),
// app-shell.kt, in nativeRoute:
"podcast" -> PodcastHome
```

`menu_podcast` is not defined by the module (it lives in the app's menu strings): add
`<string name="menu_podcast">Radio</string>` and `<string name="menu_podcast">الإذاعة</string>` to the app's
`values` / `values-ar` menu strings, and import `org.hogwarts.android.feature.podcast.navigation.PodcastHome`.

## 4. Push (optional, additive) — `core/push/.../notification-handler.kt`

`fcm-service.kt` needs no change: the tap already carries `deep_link` and `PushDeepLink` normalises it.
To post `podcast_episode` on the announcements channel rather than the default one, add to `channelForType`:

```kotlin
            type == "podcast_episode" -> CHANNEL_ANNOUNCEMENTS
```

## Notes

- The mini-player is drawn inside each podcast screen (home, library, show). To float it over the whole app,
  call `PodcastMiniPlayer(onOpenPlayer = …)` once in the shell scaffold instead and drop it from the three screens.
- Share links use `BrandConfig.school`: `https://<school>.balqalam.com/<lang>/podcast/<showId>`.
- Progress is saved by the service (10 s, pause, stop), so it also lands when the UI is gone.
