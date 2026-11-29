package org.hogwarts.android.feature.live.ui.room

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import livekit.org.webrtc.RendererCommon
import org.hogwarts.android.feature.live.R
import org.hogwarts.android.feature.live.ui.room.board.BoardPanel
import org.hogwarts.android.feature.live.ui.room.board.BoardPerson
import org.hogwarts.android.feature.live.ui.room.board.BoardReducer
import org.hogwarts.android.feature.live.ui.session.LiveIcons

private val STAGE = Color(0xFF000000)
private val TILE = Color(0xFF1C1C1E)
/** The lumos player's glass, without the blur Compose cannot draw behind: a dark wash holds over any picture. */
private val GLASS = Color(0xFF1C1C1E).copy(alpha = 0.72f)
private val LIVE_RED = Color(0xFFFF3B30)

/**
 * `/live/[id]/room`, native. The stage the web draws — a screen share when
 * there is one, else the cameras, the lone camera full-bleed, "alone in the
 * room" when there is nobody to show — under glass chrome: the live marker
 * and title at the top, Close at the top end, and the microphone and camera
 * at the foot, with the class tools the school switched on: screen share
 * (the teacher; a student with the student-share tool), raised hands, chat
 * and the host's mute-all — on the web room's own wire (`ClassWire`), so app
 * and web sit in one class. The whiteboard (`board/`) is the class channel's `wb.*` messages. Still
 * left to the web: questions, polls, slides and the quality menu.
 */
@Composable
fun LiveRoomScreen(
    onClose: () -> Unit,
    onOpenHref: (String) -> Unit,
    onOpenUrl: (String) -> Unit = {},
    viewModel: LiveRoomViewModel = hiltViewModel(),
) {
    // A second entry for a class this phone is already in shows the first one's room instead of joining again.
    LiveRoomContent(onClose, onOpenHref, onOpenUrl, viewModel.twin ?: viewModel)
}

@Composable
private fun LiveRoomContent(
    onClose: () -> Unit,
    onOpenHref: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    viewModel: LiveRoomViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Coming back to a room already left (a stale entry under the one just closed): nothing to show, close it.
    LaunchedEffect(Unit) {
        val phase = state.phase
        if (phase is RoomPhase.Over && phase.why == RoomPhase.Why.Left) onClose()
    }
    // The update check stays silent while a class is on (see LiveRoomPresence).
    DisposableEffect(Unit) {
        org.hogwarts.android.core.common.brand.LiveRoomPresence.enter()
        onDispose { org.hogwarts.android.core.common.brand.LiveRoomPresence.leave() }
    }
    var pending by remember { mutableStateOf<String?>(null) }
    var micDenied by remember { mutableStateOf(false) }
    var cameraDenied by remember { mutableStateOf(false) }
    // "Asked before" outlives a recomposition and a rotation; with no rationale left it means blocked for good.
    var micAsked by rememberSaveable { mutableStateOf(false) }
    var cameraAsked by rememberSaveable { mutableStateOf(false) }
    // The one guide dialog: which device, rationale or blocked, and whether a screen share started it.
    var guideKind by remember { mutableStateOf<PermissionKind?>(null) }
    var guideState by remember { mutableStateOf(PermissionState.BLOCKED) }
    var guideForShare by remember { mutableStateOf(false) }
    fun permissionOf(kind: PermissionKind) =
        if (kind == PermissionKind.MIC) Manifest.permission.RECORD_AUDIO else Manifest.permission.CAMERA
    fun stateOf(kind: PermissionKind): PermissionState {
        val permission = permissionOf(kind)
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        val activity = context as? Activity
        val rationale = activity != null &&
            androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        return permissionState(granted, if (kind == PermissionKind.MIC) micAsked else cameraAsked, rationale)
    }
    /** A denial always ends in the guide: explain and re-ask, or walk to the settings. */
    fun showGuide(kind: PermissionKind, forShare: Boolean = false) {
        val st = stateOf(kind)
        if (st == PermissionState.GRANTED || st == PermissionState.ASK) return
        guideKind = kind
        guideState = st
        guideForShare = forShare
    }
    // Screen share: the system's consent dialog, then the SDK's capture service.
    val share = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) viewModel.startShare(data)
        // A closed dialog is a choice, not a failure: nothing to say.
    }
    fun launchShare() {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        // The whole screen only. Android 14+ also offers "A single app", which jumps straight into
        // the chosen app: ours is then in the background when the capture service must start, the
        // system refuses it, and nothing is shared (a teacher on Android 15, 11-16).
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }
        share.launch(intent)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        when (pending) {
            Manifest.permission.RECORD_AUDIO -> {
                micDenied = !granted
                if (granted) viewModel.setMic(true) else showGuide(PermissionKind.MIC)
            }
            Manifest.permission.CAMERA -> {
                cameraDenied = !granted
                if (granted) viewModel.setCamera(true) else showGuide(PermissionKind.CAMERA)
            }
            // Sharing needs the microphone: the capture service also carries the teacher's voice
            // (typed "microphone"), and Android 14+ refuses that service without the permission.
            SHARE_WITH_SOUND -> if (granted) launchShare() else {
                micDenied = true
                showGuide(PermissionKind.MIC, forShare = true)
            }
        }
        pending = null
    }
    // Entry: a teacher comes in live, so ask for the microphone (and camera) right away.
    val askEntry = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val cam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        micDenied = !mic
        cameraDenied = state.wantsCamera && !cam
        viewModel.applyEntry(mic, cam)
        if (!mic) showGuide(PermissionKind.MIC) else if (state.wantsCamera && !cam) showGuide(PermissionKind.CAMERA)
    }
    LaunchedEffect(state.entryPending) {
        if (!state.entryPending) return@LaunchedEffect
        val missing = buildList {
            if (state.wantsMic) add(Manifest.permission.RECORD_AUDIO)
            if (state.wantsCamera) add(Manifest.permission.CAMERA)
        }.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            viewModel.applyEntry(micGranted = true, cameraGranted = true)
        } else {
            if (Manifest.permission.RECORD_AUDIO in missing) micAsked = true
            if (Manifest.permission.CAMERA in missing) cameraAsked = true
            askEntry.launch(missing.toTypedArray())
        }
    }
    /** Granted: [enable]; never asked: the system prompt; denied: the guide. */
    fun turnOn(kind: PermissionKind, enable: () -> Unit) {
        val permission = permissionOf(kind)
        when (stateOf(kind)) {
            PermissionState.GRANTED -> enable()
            PermissionState.ASK -> {
                if (kind == PermissionKind.MIC) micAsked = true else cameraAsked = true
                pending = permission
                ask.launch(permission)
            }
            PermissionState.RATIONALE, PermissionState.BLOCKED -> showGuide(kind)
        }
    }
    fun turnMicBackOn() = turnOn(PermissionKind.MIC) { viewModel.setMic(true) }
    fun startShare() {
        val mic = Manifest.permission.RECORD_AUDIO
        when (stateOf(PermissionKind.MIC)) {
            PermissionState.GRANTED -> launchShare()
            PermissionState.ASK -> {
                micAsked = true
                pending = SHARE_WITH_SOUND
                ask.launch(mic)
            }
            PermissionState.RATIONALE, PermissionState.BLOCKED -> showGuide(PermissionKind.MIC, forShare = true)
        }
    }
    // Back from the settings page: a permission now allowed turns its device on by itself.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        fun granted(permission: String) =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (granted(Manifest.permission.RECORD_AUDIO) && (micDenied || guideKind == PermissionKind.MIC)) {
            micDenied = false
            if (guideKind == PermissionKind.MIC) guideKind = null
            viewModel.setMic(true)
            android.widget.Toast.makeText(context, R.string.live_perm_mic_on_done, android.widget.Toast.LENGTH_SHORT).show()
        }
        if (granted(Manifest.permission.CAMERA) && (cameraDenied || guideKind == PermissionKind.CAMERA)) {
            cameraDenied = false
            if (guideKind == PermissionKind.CAMERA) guideKind = null
            viewModel.setCamera(true)
            android.widget.Toast.makeText(context, R.string.live_perm_camera_on_done, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    guideKind?.let { kind ->
        PermissionGuide(
            kind = kind,
            state = guideState,
            forShare = guideForShare,
            onAllow = {
                guideKind = null
                if (kind == PermissionKind.MIC) micAsked = true else cameraAsked = true
                pending = if (guideForShare) SHARE_WITH_SOUND else permissionOf(kind)
                ask.launch(permissionOf(kind))
            },
            onOpenSettings = { openAppSettings(context) },
            onLater = { guideKind = null },
        )
    }
    var panel by remember { mutableStateOf<Panel?>(null) }
    LaunchedEffect(panel) { viewModel.setChatOpen(panel == Panel.Chat) }
    // The whiteboard fills the stage while the host has it up; anyone may fold it away for themselves.
    val board by viewModel.board.collectAsStateWithLifecycle()
    var boardFolded by remember { mutableStateOf(false) }
    LaunchedEffect(board.show) { if (board.show) boardFolded = false }
    val boardVisible = board.show && !boardFolded
    val canDrawBoard = BoardReducer.canDrawOn(board.grant, viewModel.localIdentity, state.isHost)
    val leave = {
        viewModel.leave()
        onClose()
    }
    // Back inside a class asks first: teachers pressed it by mistake and dropped out of their own class.
    var confirmLeave by remember { mutableStateOf(false) }
    BackHandler(onBack = { if (panel != null) panel = null else if (boardVisible) boardFolded = true else confirmLeave = true })
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.live_room_leave_confirm)) },
            confirmButton = {
                TextButton(onClick = { confirmLeave = false; leave() }) { Text(stringResource(R.string.live_room_leave)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.live_room_stay)) }
            },
        )
    }

    val view = androidx.compose.ui.platform.LocalView.current
    // The board turns the room on its side and hides the system bars, so the 16:9 page fills the
    // screen; both are put back the moment the board folds or the room closes. The room itself
    // lives in the ViewModel (and the activity handles the rotation), so the call stays connected.
    DisposableEffect(boardVisible) {
        val activity = context as? Activity
        val window = activity?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val previousOrientation = activity?.requestedOrientation
        val previousBehavior = controller?.systemBarsBehavior
        if (boardVisible && activity != null) {
            activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (boardVisible && activity != null) {
                previousOrientation?.let { activity.requestedOrientation = it }
                controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                previousBehavior?.let { controller.systemBarsBehavior = it }
            }
        }
    }
    // Over the board the room chrome stays out of the way; a tap on the dark surround brings it for a few seconds.
    var chromeTapped by remember { mutableStateOf(false) }
    LaunchedEffect(chromeTapped, boardVisible) {
        if (chromeTapped) {
            kotlinx.coroutines.delay(4_000)
            chromeTapped = false
        }
    }
    // The board opens with the controls showing, so the teacher sees where they went; then they fold.
    LaunchedEffect(boardVisible) { chromeTapped = boardVisible }
    val chromeShown = !boardVisible || chromeTapped

    // Light status-bar icons over the black stage, restored on the way out.
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val before = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (before != null) {
                controller.isAppearanceLightStatusBars = before
                controller.isAppearanceLightNavigationBars = before
            }
        }
    }

    Box(Modifier.fillMaxSize().background(STAGE)) {
        when (val phase = state.phase) {
            RoomPhase.Joining -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            is RoomPhase.External -> androidx.compose.runtime.LaunchedEffect(phase) {
                val url = phase.url
                if (url != null) onOpenUrl(url) else onOpenHref("/live/${viewModel.sessionId}")
                onClose()
            }
            RoomPhase.Waiting -> Notice(
                stringResource(R.string.live_err_not_started),
                primary = stringResource(R.string.live_room_back_to_class),
                onPrimary = { onOpenHref("/live/${viewModel.sessionId}") },
            )
            is RoomPhase.Refused -> Notice(
                refusal(phase.code), primary = stringResource(R.string.live_room_back_to_class),
                onPrimary = { onOpenHref("/live/${viewModel.sessionId}") },
            )
            is RoomPhase.Over -> if (phase.why == RoomPhase.Why.Left) Unit else Notice(
                stringResource(
                    when (phase.why) {
                        RoomPhase.Why.Removed -> R.string.live_room_removed_by_host
                        RoomPhase.Why.Elsewhere -> R.string.live_room_opened_elsewhere
                        RoomPhase.Why.Ended -> R.string.live_room_class_ended
                        else -> R.string.live_room_connection_lost
                    },
                ),
                primary = if (phase.why == RoomPhase.Why.Lost) stringResource(R.string.live_room_rejoin) else null,
                onPrimary = viewModel::join,
                secondary = stringResource(R.string.live_room_back_to_class),
                onSecondary = { onOpenHref("/live/${viewModel.sessionId}") },
            )
            RoomPhase.Connected, RoomPhase.Reconnecting -> {
                if (boardVisible) {
                    BoardPanel(
                        board = board,
                        isHost = state.isHost,
                        canDraw = canDrawBoard,
                        localIdentity = viewModel.localIdentity,
                        people = state.tiles.filter { !it.isLocal && !it.isHost && it.identity.isNotEmpty() }.map { BoardPerson(it.identity, it.name) },
                        onStroke = viewModel::boardStroke,
                        onDraft = viewModel::boardDraft,
                        onRemove = viewModel::boardRemove,
                        onClear = viewModel::boardClear,
                        onGrant = viewModel::boardGrant,
                        onSurroundTap = { chromeTapped = !chromeTapped },
                    )
                    // An upright phone has no strip for the teacher: their picture floats in the corner.
                    val teacher = state.tiles.firstOrNull { it.isHost && !it.isLocal && it.camera != null }
                    if (teacher != null && LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT) {
                        Box(
                            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 72.dp, end = 12.dp)
                                .size(width = 80.dp, height = 107.dp),
                        ) { TileView(viewModel.room, teacher, lone = false, modifier = Modifier.fillMaxSize()) }
                    }
                } else {
                    Stage(viewModel.room, state)
                }
                if (chromeShown) Chrome(
                    state = state,
                    board = BoardButton(
                        shown = state.tools.whiteboard && (state.isHost || board.show),
                        up = boardVisible,
                    ),
                    onBoard = {
                        when {
                            !state.isHost -> boardFolded = !boardFolded
                            !board.show -> viewModel.boardShow(true)
                            boardFolded -> boardFolded = false
                            else -> viewModel.boardShow(false)
                        }
                    },
                    onClose = leave,
                    onMic = { if (state.micOn) viewModel.setMic(false) else turnOn(PermissionKind.MIC) { viewModel.setMic(true) } },
                    onCamera = { if (state.cameraOn) viewModel.setCamera(false) else turnOn(PermissionKind.CAMERA) { viewModel.setCamera(true) } },
                    onShare = { if (state.shareOn) viewModel.stopShare() else startShare() },
                    onHand = { viewModel.setHand(!state.handUp) },
                    onHands = { panel = if (panel == Panel.Hands) null else Panel.Hands },
                    onChat = { panel = if (panel == Panel.Chat) null else Panel.Chat },
                )
                if (RoomDefaults.showMicBanner(state.isHost, state.micOn, inRoom = true, entrySettled = !state.entryPending)) {
                    MicOffBanner(onTurnOn = ::turnMicBackOn)
                }
                val bannerUp = RoomDefaults.showMicBanner(state.isHost, state.micOn, inRoom = true, entrySettled = !state.entryPending)
                // Dismissed with "later": a small chip for everyone, so the way back to the fix stays in reach.
                if (guideKind == null && ((micDenied && !bannerUp) || cameraDenied)) {
                    val chipKind = if (micDenied && !bannerUp) PermissionKind.MIC else PermissionKind.CAMERA
                    PermissionChip(chipKind, onClick = { showGuide(chipKind) })
                }
                NoticePill(state.notice, onShown = viewModel::noticeShown)
                when (panel) {
                    Panel.Chat -> ChatPanel(state, onSend = { viewModel.sendChat(it) }, onClose = { panel = null })
                    Panel.Hands -> HandsPanel(
                        state,
                        onLower = { viewModel.clearHand(it) },
                        onLowerAll = viewModel::clearAllHands,
                        onMuteAll = viewModel::muteAll,
                        onClose = { panel = null },
                    )
                    null -> Unit
                }
                if (phase == RoomPhase.Reconnecting) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = Color.White)
                            Text(stringResource(R.string.live_room_reconnecting), color = Color.White, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun refusal(code: String?): String = stringResource(
    when (code) {
        "NOT_AUTHENTICATED" -> R.string.live_err_not_authenticated
        "MISSING_SCHOOL", "SCHOOL_NOT_FOUND" -> R.string.live_err_missing_school
        "UNAUTHORIZED" -> R.string.live_err_unauthorized
        "LIVE_CLASS_NOT_FOUND" -> R.string.live_err_not_found
        "LIVE_CLASS_PARTICIPANT_DENIED" -> R.string.live_err_participant_denied
        "LIVE_CLASS_INVALID_STATE" -> R.string.live_err_invalid_state
        "LIVE_CLASS_PROVIDER_UNAVAILABLE" -> R.string.live_err_provider_unavailable
        "LIVE_CLASS_MAX_CONCURRENT" -> R.string.live_err_max_concurrent
        "LIVE_CLASS_ROOM_FULL" -> R.string.live_err_room_full
        "LIVE_CLASS_NOT_STARTED", "LIVE_CLASS_TOO_EARLY" -> R.string.live_err_not_started
        else -> R.string.live_err_token_failed
    },
)

@Composable
private fun Stage(room: Room, state: RoomUiState) {
    val share = state.share
    val tiles = state.tiles
    when {
        // Our own screen, drawn back onto itself, would mirror forever: say it instead.
        share != null && state.shareIsMine -> Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(LiveIcons.ScreenShare, null, tint = Color.White, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.live_room_sharing_now), color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
            }
        }
        share != null -> VideoView(room, share, fit = true, modifier = Modifier.fillMaxSize())
        tiles.size == 1 && tiles[0].isLocal && tiles[0].camera == null -> Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), Alignment.Center) {
            Text(stringResource(R.string.live_room_alone_in_room), color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
        tiles.size == 1 -> TileView(room, tiles[0], lone = true, modifier = Modifier.fillMaxSize())
        else -> Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(top = 64.dp, bottom = 96.dp, start = 8.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tiles.chunked(2).forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { TileView(room, it, lone = false, modifier = Modifier.weight(1f).fillMaxSize()) }
                    if (row.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TileView(room: Room, tile: Tile, lone: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(if (lone) 0.dp else 12.dp)
    Box(
        modifier.clip(shape).background(TILE)
            .then(if (tile.speaking && !lone) Modifier.border(2.dp, Color(0xFF34C759), shape) else Modifier),
    ) {
        val camera = tile.camera
        if (camera != null) {
            VideoView(room, camera, fit = false, mirror = tile.isLocal, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                Modifier.align(Alignment.Center).size(72.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                Alignment.Center,
            ) {
                Text(tile.name.take(1), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (!lone) {
            Row(
                Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!tile.micOn) Icon(LiveIcons.MicOff, null, tint = Color.White, modifier = Modifier.size(12.dp))
                val label = when {
                    tile.isLocal -> stringResource(R.string.live_room_you)
                    tile.isHost -> "${tile.name} · ${stringResource(R.string.live_room_host)}"
                    else -> tile.name
                }
                Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A LiveKit video track on a texture renderer bound to the room's EGL context. */
@Composable
private fun VideoView(room: Room, track: VideoTrack, fit: Boolean, modifier: Modifier, mirror: Boolean = false) {
    val context = LocalContext.current
    val renderer = remember {
        TextureViewRenderer(context).also { room.initVideoRenderer(it) }
    }
    DisposableEffect(renderer) { onDispose { renderer.release() } }
    DisposableEffect(track) {
        track.addRenderer(renderer)
        onDispose { track.removeRenderer(renderer) }
    }
    AndroidView(
        factory = { renderer },
        update = {
            it.setMirror(mirror)
            it.setScalingType(if (fit) RendererCommon.ScalingType.SCALE_ASPECT_FIT else RendererCommon.ScalingType.SCALE_ASPECT_FILL)
        },
        modifier = modifier,
    )
}

/** Glass chrome over the stage, as the lumos player's: live marker and title, Close, then mic and camera. */
@Composable
private fun Chrome(
    state: RoomUiState,
    board: BoardButton,
    onBoard: () -> Unit,
    onClose: () -> Unit,
    onMic: () -> Unit,
    onCamera: () -> Unit,
    onShare: () -> Unit,
    onHand: () -> Unit,
    onHands: () -> Unit,
    onChat: () -> Unit,
) {
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.align(Alignment.TopStart).padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.weight(1f, fill = false).clip(CircleShape).background(GLASS).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(LIVE_RED))
                Text(stringResource(R.string.live_room_live), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (state.title.isNotBlank()) {
                    Text(state.title, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.weight(0.01f))
            GlassButton(LiveIcons.X, stringResource(R.string.live_room_leave), onClick = onClose)
        }
        // ONE row of equal glass discs, as the web room's phone row
        // (`control-bar.tsx`): camera · mic · hand(s) · share · discussion.
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassButton(
                if (state.cameraOn) LiveIcons.Video else LiveIcons.VideoOff,
                stringResource(if (state.cameraOn) R.string.live_room_camera else R.string.live_room_camera_off),
                // Off tints the glyph rather than lighting a second red disc beside the mic's.
                glyph = if (state.cameraOn) Color.White else CAMERA_OFF_RED, onClick = onCamera,
            )
            GlassButton(
                if (state.micOn) LiveIcons.Mic else LiveIcons.MicOff,
                stringResource(if (state.micOn) R.string.live_room_mic else R.string.live_room_mic_muted),
                // Muted keeps the red disc: the one alarm in the row.
                fill = if (state.micOn) null else MUTED_RED, onClick = onMic,
            )
            if (state.tools.hands) {
                if (state.isHost) {
                    GlassButton(LiveIcons.Hand, stringResource(R.string.live_room_hands), badge = state.hands.size, onClick = onHands)
                } else {
                    GlassButton(
                        LiveIcons.Hand,
                        stringResource(if (state.handUp) R.string.live_room_lower_hand else R.string.live_room_raise_hand),
                        fill = if (state.handUp) AMBER else null, glyph = if (state.handUp) Color.Black else Color.White,
                        onClick = onHand,
                    )
                }
            }
            if (state.canShare) {
                GlassButton(
                    if (state.shareOn) LiveIcons.ScreenShareOff else LiveIcons.ScreenShare,
                    stringResource(if (state.shareOn) R.string.live_room_stop_share else R.string.live_room_share),
                    fill = if (state.shareOn) SHARE_BLUE else null, onClick = onShare,
                )
            }
            if (board.shown) {
                GlassButton(
                    LiveIcons.Presentation,
                    stringResource(if (state.isHost) (if (board.up) R.string.live_board_hide else R.string.live_board_show) else R.string.live_board_title),
                    fill = if (board.up) SHARE_BLUE else null, onClick = onBoard,
                )
            }
            if (state.tools.chat) {
                GlassButton(LiveIcons.Message, stringResource(R.string.live_room_chat), badge = state.chatUnread, onClick = onChat)
            }
        }
    }
}

/** A 48dp glass disc — every control in the row, one size (the web's `disc`). */
@Composable
private fun GlassButton(
    icon: ImageVector,
    label: String,
    fill: Color? = null,
    glyph: Color = Color.White,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    Box(Modifier.size(48.dp)) {
        Box(
            Modifier.matchParentSize().clip(CircleShape).background(fill ?: GLASS)
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
            Alignment.Center,
        ) {
            Icon(icon, label, tint = glyph, modifier = Modifier.size(22.dp))
        }
        if (badge > 0) {
            Text(
                badge.toString(), color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopEnd).padding().clip(CircleShape).background(AMBER)
                    .widthIn(min = 20.dp).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

/** The row's colours, from the web room: muted red disc, camera-off red glyph, sharing blue, a raised hand amber. */
private val MUTED_RED = Color(0xFFDC2626).copy(alpha = 0.85f)
private val CAMERA_OFF_RED = Color(0xFFF87171)
private val AMBER = Color(0xFFFBBF24)
private val SHARE_BLUE = Color(0xFF0284C7).copy(alpha = 0.9f)

private enum class Panel { Chat, Hands }

/** The whiteboard disc in the bottom row: [shown] when there is one to reach, [up] while it fills the stage. */
private data class BoardButton(val shown: Boolean, val up: Boolean)

/** `pending` marker: the microphone permission was asked on the way to a screen share. */
private const val SHARE_WITH_SOUND = "share-with-sound"

/** The small "blocked — tap to fix" chip under the top bar. */
@Composable
private fun PermissionChip(kind: PermissionKind, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 120.dp, start = 16.dp, end = 16.dp), Alignment.TopCenter) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(MUTED_RED).clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(LiveIcons.MicOff, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(
                stringResource(if (kind == PermissionKind.MIC) R.string.live_perm_chip_mic else R.string.live_perm_chip_camera),
                color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** The teacher's mic is off: a persistent bar at the top of the room, not a toast. */
@Composable
private fun MicOffBanner(onTurnOn: () -> Unit) {
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), Alignment.TopCenter) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MUTED_RED).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(LiveIcons.MicOff, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.live_room_mic_off_banner), color = Color.White, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onTurnOn) {
                Text(stringResource(R.string.live_room_mic_turn_on), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A notice over the stage for a few seconds — the web's room toasts. */
@Composable
private fun NoticePill(notice: RoomNotice?, onShown: () -> Unit) {
    if (notice == null) return
    LaunchedEffect(notice) {
        kotlinx.coroutines.delay(4000)
        onShown()
    }
    val text = when (notice) {
        is RoomNotice.HandRaised -> stringResource(R.string.live_room_hand_raised_by, notice.name)
        RoomNotice.HandLowered -> stringResource(R.string.live_room_hand_lowered)
        RoomNotice.MutedByHost -> stringResource(R.string.live_room_muted_by_host)
        RoomNotice.MutedAll -> stringResource(R.string.live_room_muted_all)
        RoomNotice.ShareFailed -> stringResource(R.string.live_room_share_failed)
        RoomNotice.ShareNoSound -> stringResource(R.string.live_room_share_no_sound)
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 72.dp, start = 16.dp, end = 16.dp), Alignment.TopCenter) {
        Text(
            text, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.clip(CircleShape).background(GLASS).padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

/** A sheet over the lower stage, the call still visible above it. */
@Composable
private fun Sheet(title: String, onClose: () -> Unit, action: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onClose)) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.62f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(TILE)
                .clickable(enabled = false) {}
                .navigationBarsPadding().imePadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                action?.invoke()
                Box(Modifier.width(8.dp))
                GlassButton(LiveIcons.X, stringResource(R.string.live_room_close), onClick = onClose)
            }
            content()
        }
    }
}

@Composable
private fun ChatPanel(state: RoomUiState, onSend: (String) -> Unit, onClose: () -> Unit) {
    var draft by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(state.chat.size) { if (state.chat.isNotEmpty()) list.animateScrollToItem(state.chat.size - 1) }
    Sheet(stringResource(R.string.live_room_chat), onClose) {
        Column(Modifier.fillMaxSize()) {
            if (state.chat.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text(stringResource(R.string.live_room_no_messages), color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.chat, key = { it.id }) { line ->
                        Box(Modifier.fillMaxWidth(), if (line.mine) Alignment.CenterEnd else Alignment.CenterStart) {
                            Column(
                                Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(16.dp))
                                    .background(if (line.mine) SHARE_BLUE else Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                if (!line.mine) Text(line.name, color = AMBER, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(line.text, color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (draft.isEmpty()) Text(stringResource(R.string.live_room_message_placeholder), color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                    BasicTextField(
                        value = draft, onValueChange = { draft = it.take(1000) },
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(Color.White),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp),
                    )
                }
                GlassButton(LiveIcons.Send, stringResource(R.string.live_room_send), fill = if (draft.isNotBlank()) SHARE_BLUE else null) {
                    if (draft.isNotBlank()) {
                        onSend(draft)
                        draft = ""
                    }
                }
            }
        }
    }
}

@Composable
private fun HandsPanel(
    state: RoomUiState,
    onLower: (String) -> Unit,
    onLowerAll: () -> Unit,
    onMuteAll: () -> Unit,
    onClose: () -> Unit,
) {
    Sheet(
        stringResource(R.string.live_room_hands), onClose,
        action = {
            Text(
                stringResource(R.string.live_room_mute_all), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onMuteAll)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        },
    ) {
        if (state.hands.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(stringResource(R.string.live_room_no_hands), color = Color.White.copy(alpha = 0.6f), fontSize = 15.sp)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(state.hands, key = { it.identity }) { hand ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${state.hands.indexOf(hand) + 1}. ${hand.name}", color = Color.White, fontSize = 16.sp,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(R.string.live_room_clear_hand), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).background(AMBER).clickable { onLower(hand.identity) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
                item {
                    Text(
                        stringResource(R.string.live_room_lower_all), color = Color.White, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                            .clickable(onClick = onLowerAll).padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Notice(
    message: String,
    primary: String?,
    onPrimary: () -> Unit,
    secondary: String? = null,
    onSecondary: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            primary?.let {
                Text(
                    it, color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(CircleShape).background(Color.White).clickable(onClick = onPrimary)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
            secondary?.let {
                Text(
                    it, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(CircleShape).background(GLASS).clickable(onClick = onSecondary)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
    }
}

