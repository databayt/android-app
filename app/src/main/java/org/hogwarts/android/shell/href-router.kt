package org.hogwarts.android.shell

import androidx.compose.runtime.staticCompositionLocalOf
import org.hogwarts.android.core.data.tenant.UserRole
import org.hogwarts.android.feature.admin.navigation.AdminAnalysis
import org.hogwarts.android.feature.admin.navigation.AdminReadiness
import org.hogwarts.android.feature.announcements.navigation.AnnouncementDetail
import org.hogwarts.android.feature.assignments.navigation.AssignmentDetail
import org.hogwarts.android.feature.assignments.navigation.AssignmentsList
import org.hogwarts.android.feature.dashboard.navigation.Dashboard
import org.hogwarts.android.feature.events.navigation.EventsList
import org.hogwarts.android.feature.exams.navigation.ExamDetail
import org.hogwarts.android.feature.exams.navigation.ExamsUpcoming
import org.hogwarts.android.feature.exams.navigation.QuestionBank
import org.hogwarts.android.feature.library.navigation.LibraryBookDetail
import org.hogwarts.android.feature.live.navigation.LiveJoinSlot
import org.hogwarts.android.feature.live.navigation.LiveRecordings
import org.hogwarts.android.feature.lumos.navigation.LumosCertificate
import org.hogwarts.android.feature.lumos.navigation.LumosCourseDetail
import org.hogwarts.android.feature.lumos.navigation.LumosVideoLesson
import org.hogwarts.android.feature.live.navigation.LiveRoom
import org.hogwarts.android.feature.live.navigation.LiveSession
import org.hogwarts.android.feature.library.navigation.LibraryBooks
import org.hogwarts.android.feature.guardian.navigation.GuardianChildren
import org.hogwarts.android.feature.messaging.navigation.Messaging
import org.hogwarts.android.feature.notifications.navigation.NotificationPreferences
import org.hogwarts.android.feature.notifications.navigation.Notifications
import org.hogwarts.android.feature.notifications.navigation.NotificationsUnread
import org.hogwarts.android.feature.subjects.navigation.SubjectTextbook

/**
 * Opens a web path (`/attendance`, `/finance/invoice`, `/messages`…) the way
 * the web would: a native screen when one mirrors it, else the page itself.
 * Provided by [AppShell]; screens that carry server-given links use it.
 */
fun interface HrefOpener {
    fun open(href: String)
}

val LocalHrefOpener = staticCompositionLocalOf<HrefOpener> { HrefOpener { } }

/** Native route for a locale-less web path, or null to hand off to the web. */
internal fun routeForHref(href: String, role: UserRole?): Any? {
    // «المساعد»: the school's support assistant lives on the web dashboard (`?chat=1` opens it).
    if (href.contains("chat=1")) return null
    val path = href.substringBefore('?').substringBefore('#').trimEnd('/').ifEmpty { "/dashboard" }
    when (path) {
        "/dashboard" -> return Dashboard
        "/notifications" -> return Notifications
        "/notifications/unread" -> return NotificationsUnread
        "/notifications/preferences" -> return NotificationPreferences
        "/messages" -> return Messaging
        "/events" -> return EventsList
        // «جاهزية الصفوف» — the web page is /school/analysis; admins, and teachers who supervise a class.
        // The server decides (403 renders a friendly "not a supervisor" state), so a teacher's tap still opens it.
        // /school/analysis is also the school analysis report for admins («التحليل»); a teacher keeps readiness.
        "/school/analysis" -> return when (role) {
            UserRole.ADMIN, UserRole.DEVELOPER -> AdminAnalysis
            UserRole.TEACHER -> AdminReadiness
            else -> null
        }
        "/readiness" -> return if (role in READINESS_ROLES) AdminReadiness else null
        // Students read their assignments natively; staff create and grade on the web.
        "/assignments" -> return if (role == UserRole.STUDENT) AssignmentsList else null
        "/parents" -> return if (role == UserRole.GUARDIAN) GuardianChildren else null
    }
    nestedRoute(path, role)?.let { return it }
    // Only a menu page itself opens natively. A deeper page (/exams/result,
    // /announcements/templates) is a different screen: it hands off to the web
    // unless [nestedRoute] names the native screen that mirrors it.
    val item = platformNav.firstOrNull { path == it.href } ?: return null
    return nativeRoute(item.key, role)
}

/** Web sub-pages with a native mirror, matched segment by segment. */
private fun nestedRoute(path: String, role: UserRole?): Any? {
    val segments = path.trimStart('/').split('/')
    // The textbook reader is the one three-segment page with a native mirror.
    if (segments.size == 3 && segments[0] == "subjects" && segments[2] == "textbook") {
        return SubjectTextbook(segments[1])
    }
    // A timetable or dashboard tap is a SLOT link (`/live/join/<timetableId>`): the room behind it is
    // today's, decided by the server. It used to fall through to the web, which put a teacher in the
    // browser's room — no screen share, no background audio — from inside the app.
    if (segments.size == 3 && segments[0] == "live" && segments[1] == "join") {
        return LiveJoinSlot(segments[2])
    }
    if (segments.size == 3 && segments[0] == "live" && segments[1] !in LIVE_WEB_PAGES) {
        when (segments[2]) {
            "room" -> return LiveRoom(segments[1])
            "recordings" -> return LiveRecordings(segments[1])
        }
    }
    if (segments.size >= 3 && segments[0] == "lumos" && segments[1] == "courses") {
        val slug = segments[2]
        return when (segments.getOrNull(3)) {
            null -> LumosCourseDetail(slug)
            "certificate" -> LumosCertificate(slug)
            else -> if (segments.size == 4) LumosVideoLesson(slug, segments[3]) else null
        }
    }
    if (segments.size == 3 && segments[0] == "library" && segments[1] == "books") {
        return LibraryBookDetail(segments[2])
    }
    if (segments.size != 2) return null
    val (section, page) = segments
    return when (section) {
        "announcements" -> if (page !in ANNOUNCEMENT_WEB_PAGES) AnnouncementDetail(page) else null
        "library" -> if (page == "books") LibraryBooks() else null
        "assignments" -> if (role == UserRole.STUDENT && page !in ASSIGNMENT_WEB_PAGES) AssignmentDetail(page) else null
        "live" -> if (page !in LIVE_WEB_PAGES) LiveSession(page) else null
        "exams" -> when (page) {
            "upcoming" -> ExamsUpcoming
            "qbank" -> if (role in QUESTION_BANK_ROLES) QuestionBank else null
            in EXAM_WEB_PAGES -> null
            else -> ExamDetail(page)
        }
        else -> null
    }
}

/** /live tools without a native mirror (staff surfaces); any other segment is a class id. */
private val LIVE_WEB_PAGES = setOf("dashboard", "schedule", "settings", "network-test")

/** /assignments writer pages that stay on the web; any other segment is an assignment id. */
private val ASSIGNMENT_WEB_PAGES = setOf("add")

/** Writer pages under /announcements that stay on the web. */
private val ANNOUNCEMENT_WEB_PAGES = setOf("add", "templates", "archived", "settings", "config")

/** /exams sub-pages without a native mirror; any other segment is an exam id. */
private val EXAM_WEB_PAGES = setOf(
    "new", "manage", "generate", "mark", "result", "quiz", "mock", "templates",
    "certificates", "paper", "progress", "quick", "report-cards",
)

/** Roles that can open class readiness; a teacher without a homeroom class gets a 403 state on the screen. */
private val READINESS_ROLES = setOf(UserRole.ADMIN, UserRole.DEVELOPER, UserRole.TEACHER)

private val QUESTION_BANK_ROLES = setOf(UserRole.TEACHER, UserRole.ADMIN, UserRole.DEVELOPER)
