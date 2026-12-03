# Magazine («المجلة») — lines for the shell

The module is self-contained: `settings.gradle.kts` includes `:feature:magazine` and `app/build.gradle.kts`
depends on it (both already added, additive; they were clean when this was written). Hilt picks up
`MagazineModule`/`MagazineBindings`; the module has no service, permission or manifest entry.
What is left are the dirty shell files, which were not touched.

Routes (`feature.magazine.navigation`): `MagazineShelf` (web `/magazine`), `MagazineIssue(issueId)`
(web `/magazine/<id>`, and the push), `MagazineReader(issueId, page = MagazinePages.RESUME)` (web
`/magazine/<id>/<n>`). `page` is a **0-based** index; `MagazinePages.RESUME` (-1) opens at the saved `lastPage`.
The web `<n>` is 1-based: convert it with `MagazinePages.fromWebPage(n, pageCount)`; the route has no
page count at hand, so the router below clamps with `coerceAtLeast(0)` and the reader clamps the rest
(`MagazinePages.startPage`).

## 1. `app/src/main/java/org/hogwarts/android/navigation/hogwarts-nav-host.kt`

Imports:

```kotlin
import org.hogwarts.android.feature.magazine.navigation.MagazineIssue
import org.hogwarts.android.feature.magazine.navigation.MagazineReader
import org.hogwarts.android.feature.magazine.navigation.magazineGraph
```

Inside the `NavHost { … }` block, next to `podcastGraph(…)`:

```kotlin
        // Magazine (shelf, issue home, full-screen reader)
        magazineGraph(
            onOpenIssue = { issueId -> navController.navigate(MagazineIssue(issueId)) },
            onOpenReader = { issueId, page -> navController.navigate(MagazineReader(issueId, page)) { launchSingleTop = true } },
            onBack = { navController.popBackStack() },
        )
```

## 2. `app/src/main/java/org/hogwarts/android/shell/href-router.kt`

Imports:

```kotlin
import org.hogwarts.android.feature.magazine.navigation.MagazineIssue
import org.hogwarts.android.feature.magazine.navigation.MagazineReader
```

In `nestedRoute`, next to the other three-segment forms (before `if (segments.size != 2) return null`):

```kotlin
    // `/magazine/<issueId>/<n>`: the web page number is 1-based, the reader's is 0-based.
    if (segments.size == 3 && segments[0] == "magazine" && segments[1] !in MAGAZINE_WEB_PAGES) {
        val n = segments[2].toIntOrNull() ?: return MagazineIssue(segments[1])
        return MagazineReader(segments[1], (n - 1).coerceAtLeast(0))
    }
```

In the two-segment `when (section)`:

```kotlin
        "magazine" -> if (page in MAGAZINE_WEB_PAGES) null else MagazineIssue(page)
```

and next to the other web-page sets: `private val MAGAZINE_WEB_PAGES = setOf("manage")`
(`manage` is the admin issues table and editor and stays on the web). `/magazine` itself resolves through
`platformNav` + `nativeRoute` (step 3).

## 3. Menu entry «المجلة» — `shell/platform-nav.kt` and `shell/app-shell.kt`

```kotlin
// platform-nav.kt, in platformNav (every school role reads the magazine):
PlatformNavItem("magazine", R.string.menu_magazine, "/magazine", ALL),
// app-shell.kt, in nativeRoute:
"magazine" -> MagazineShelf
```

`menu_magazine` is not defined by the module (it lives in the app's menu strings): add
`<string name="menu_magazine">Magazine</string>` and `<string name="menu_magazine">المجلة</string>` to the app's
`values` / `values-ar` menu strings, and import `org.hogwarts.android.feature.magazine.navigation.MagazineShelf`.

## 4. Push `magazine_issue` — `core/push/.../fcm-service.kt` and `notification-handler.kt`

What the device receives (FCM `data`, all strings): `type = "magazine_issue"`, `issueId`, `notification_id`,
`deep_link = https://<school>.<root>/<lang>/magazine/<issueId>`, `lang`. As with the podcast, the tap already
carries `deep_link` and `PushDeepLink` normalises it to `/magazine/<issueId>`, which step 2 maps to
`MagazineIssue(issueId)`; if the handler builds the tap intent from the data map instead, use the explicit form
(open the issue, whose «اقرأ العدد / تابع القراءة» button resumes at `lastPage`):

```kotlin
// fcm-service.kt, where a tap target is chosen from the data map:
data["type"] == "magazine_issue" && data["issueId"] != null -> "/magazine/${data["issueId"]}"
```

To post it on the announcements channel rather than the default one, add to `channelForType` in
`notification-handler.kt`:

```kotlin
            type == "magazine_issue" -> CHANNEL_ANNOUNCEMENTS
```

## Notes

- Signed image URLs live 48 h and change on every response. Coil keys are `magazine-<page.id>` (never the URL), and
  the reader re-fetches the issue **once** per visit when an image fails (403), then carries on from the same page;
  a second failure shows «تعذّر تحميل هذه الصفحة».
- Reading position: `POST /read` with the 0-based page, ~1.5 s after the reader stops on a page (`ReadDebounce`),
  and at once on close, system back and `ON_STOP`. The reader opens at the requested page, else `lastPage`.
- RTL: the pager follows the layout direction (page 1 on the right in Arabic; next = swipe left). Pinch / double-tap
  zoom is per page; the pager's own swipe is off while a page is zoomed.
- Share links use `BrandConfig.school`: `https://<school>.balqalam.com/<lang>/magazine/<issueId>`. «تحميل PDF» opens
  the signed `pdfUrl` with `ACTION_VIEW` (the browser downloads it; it is served as an attachment).
- The three stat tiles use a fixed yellow / blue / green (`MagazineTones`), the school's own magazine palette, not theme colours.
