package com.maskedsyntax.patterns.ui.practice

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maskedsyntax.patterns.AppContainer
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.codec.DartTimestamp
import com.maskedsyntax.patterns.data.records.ExposureMaterial
import com.maskedsyntax.patterns.data.records.MaterialType
import com.maskedsyntax.patterns.data.records.materialType
import com.maskedsyntax.patterns.ui.LocalStrings
import com.maskedsyntax.patterns.data.l10n.StringTable
import com.maskedsyntax.patterns.ui.components.SectionIntro
import com.maskedsyntax.patterns.ui.l10n
import com.maskedsyntax.patterns.ui.nav.LocalNavigator
import com.maskedsyntax.patterns.ui.nav.LocalRepository
import com.maskedsyntax.patterns.ui.nav.Route
import com.maskedsyntax.patterns.ui.components.DoodlePose
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.maskedsyntax.patterns.ui.theme.Keylines
import com.maskedsyntax.patterns.ui.theme.screenMargin

private fun StringTable.materials(key: String) = string("exposureMaterialsText", "key" to key)

private val MaterialType.icon
    get() = when (this) {
        MaterialType.Script -> R.drawable.ic_book
        MaterialType.LoopTape -> R.drawable.ic_waves
        MaterialType.Image -> R.drawable.ic_image
        MaterialType.Link -> R.drawable.ic_link
    }

private fun StringTable.typeLabel(type: MaterialType) = materials(
    when (type) {
        MaterialType.Script -> "typeScript"
        MaterialType.LoopTape -> "typeLoopTape"
        MaterialType.Image -> "typeImage"
        MaterialType.Link -> "typeLink"
    },
)

/**
 * `ExposureMaterialsScreen`: scripts, loop tapes, images and links to practise with. Opened
 * from a hierarchy step ([stepId]), it shows that step's materials and new ones attach to it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExposureMaterialsScreen(container: AppContainer, stepId: Long?, hierarchyId: Long?) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val materials by remember(repository) { repository.exposureMaterials().loadable() }.collectAsStateWithLifecycle(Loadable.Loading)
    var choosing by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ExposureMaterial?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(navigator.messages) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { choosing = true },
                icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                text = { Text(strings.materials("newAction"), fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        ToolPage(strings.materials("title"), strings.materials("subtitle"), Modifier.padding(padding)) {
            SectionIntro("exposureMaterials", container.preferences)
            when (val current = materials) {
                Loadable.Loading -> ToolSpinner()
                Loadable.Failed -> ToolMuted(strings.materials("loadError"))
                is Loadable.Ready -> {
                    val list = if (stepId == null) current.items else current.items.filter { it.linkedStepId == stepId }
                    if (list.isEmpty()) {
                        ToolEmpty(DoodlePose.Neutral, strings.materials("emptyTitle"), strings.materials("emptyBody"), strings.materials("addAction")) { choosing = true }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (m in list) MaterialCard(container, m, onDelete = { deleting = m })
                        }
                    }
                }
            }
        }
    }

    if (choosing) {
        ModalBottomSheet(onDismissRequest = { choosing = false }) {
            Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                for (type in MaterialType.entries) {
                    ListItem(
                        headlineContent = { Text(strings.typeLabel(type)) },
                        leadingContent = { Icon(painterResource(type.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(role = Role.Button) {
                            choosing = false
                            navigator.open(Route.ExposureMaterialEdit(type.ordinal, stepId, hierarchyId))
                        },
                    )
                }
            }
        }
    }
    deleting?.let { m -> ConfirmMaterialDelete(container, m, onDone = { deleting = null }) }
}

/** `confirmExposureMaterialDelete`: asks first, then removes the row and its file. */
@Composable
internal fun ConfirmMaterialDelete(container: AppContainer, material: ExposureMaterial, onDone: () -> Unit) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    ConfirmSheet(
        title = strings.materials("deleteTitle"),
        body = strings.materials("deleteBody"),
        keep = strings.materials("cancel"),
        confirm = strings.materials("deleteAction"),
        onDismiss = onDone,
        onConfirm = {
            onDone()
            scope.launch {
                val deleted = runCatching {
                    withContext(Dispatchers.IO) {
                        material.id?.let(repository::deleteExposureMaterial)
                        material.fileName?.let(container.materials::delete)
                    }
                }.isSuccess
                navigator.showMessage(strings.materials(if (deleted) "deleteSuccess" else "deleteError"))
            }
        },
    )
}

/** `MaterialCard`: the type's icon, the title, delete, and what opens or plays it. */
@Composable
internal fun MaterialCard(container: AppContainer, material: ExposureMaterial, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val type = material.materialType ?: MaterialType.Script
    var script by remember { mutableStateOf(false) }
    var image by remember { mutableStateOf<File?>(null) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(type.icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(material.title.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = strings.materials("deleteTooltip"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.padding(end = 12.dp)) {
                when (type) {
                    MaterialType.Script -> MaterialAction(R.drawable.ic_book, strings.materials("readScript")) { script = true }
                    MaterialType.Link -> MaterialAction(R.drawable.ic_open, material.url ?: strings.materials("openLink")) {
                        if (!openLink(context, material.url)) navigator.showMessage(strings.materials("linkError"))
                    }
                    MaterialType.Image -> MaterialAction(R.drawable.ic_eye, strings.materials("viewImage")) {
                        val file = material.fileName?.let { runCatching { container.materials.resolve(it) }.getOrNull() }
                        if (file == null || !file.exists()) navigator.showMessage(strings.materials("imageMissing")) else image = file
                    }
                    MaterialType.LoopTape -> LoopTapePlayer(
                        file = material.fileName?.let { runCatching { container.materials.resolve(it) }.getOrNull() },
                    )
                }
            }
        }
    }
    if (script) ScriptSheet(material) { script = false }
    image?.let { ImageViewer(it) { image = null } }
}

private fun openLink(context: Context, url: String?): Boolean {
    val uri = url?.let { runCatching { it.toUri() }.getOrNull() } ?: return false
    if (uri.scheme.isNullOrEmpty()) return false
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

/** `_ActionButton`: a tinted, full-width row that reads, opens or shows a material. */
@Composable
private fun MaterialAction(icon: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScriptSheet(material: ExposureMaterial, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = screenMargin(), end = screenMargin(), bottom = 24.dp)) {
            Text(material.title.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(12.dp))
            Text(material.text.orEmpty(), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A full-screen, pinch-to-zoom view of a stored image, on black, as Flutter shows it. */
@Composable
private fun ImageViewer(file: File, onDismiss: () -> Unit) {
    val bitmap by produceBitmap(file, maxSide = 2048)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val transform = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 5f)
        offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            bitmap?.let {
                Image(
                    it.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().transformable(transform).graphicsLayer {
                        scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                    },
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = l10n("closeAction"), tint = Color.White)
            }
        }
    }
}

/** Decodes [file] off the main thread, scaled down so its longer side is at most [maxSide]. */
@Composable
private fun produceBitmap(file: File, maxSide: Int) = androidx.compose.runtime.produceState<Bitmap?>(null, file) {
    value = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}

/** `LoopTapePlayer`: play [file] on a loop, or stop. Stops when the screen leaves. */
@Composable
internal fun LoopTapePlayer(file: File?) {
    val strings = LocalStrings.current
    val navigator = LocalNavigator.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun stop() {
        player?.runCatching { stop(); release() }
        player = null
    }
    DisposableEffect(file) { onDispose { stop() } }
    LifecycleStartEffect(Unit) { onStopOrDispose { stop() } }
    val playing = player != null
    val label = strings.materials(if (playing) "stop" else "playLoop")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(role = Role.Switch) {
                if (playing) {
                    stop()
                } else if (file == null || !file.exists()) {
                    navigator.showMessage(strings.materials("recordingMissing"))
                } else {
                    player = runCatching {
                        MediaPlayer().apply {
                            setDataSource(file.path)
                            isLooping = true
                            prepare()
                            start()
                        }
                    }.getOrNull()
                    if (player == null) navigator.showMessage(strings.materials("recordingMissing"))
                }
            }
            .semantics { stateDescription = label }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(if (playing) R.drawable.ic_stop else R.drawable.ic_play),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

// Editor -------------------------------------------------------------------------------------

/**
 * `ExposureMaterialEditScreen`: a title and the type's content: script text, a link, an
 * image from the photo picker, or a loop tape recorded here. Files are copied into the
 * materials folder only on save; a recording's scratch file is deleted on save, re-record
 * and close.
 */
@Composable
fun ExposureMaterialEditScreen(container: AppContainer, typeIndex: Int, stepId: Long?, hierarchyId: Long?) {
    val navigator = LocalNavigator.current
    val repository = LocalRepository.current
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val type = MaterialType.entries.getOrElse(typeIndex) { MaterialType.Script }
    var title by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    // The picked image's private copy and the finished recording, both in the cache folder.
    var imagePath by rememberSaveable { mutableStateOf<String?>(null) }
    var recordedPath by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val recorder = remember { LoopTapeRecorder(context) }
    val activity = androidx.activity.compose.LocalActivity.current
    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            // Nothing private stays in the cache once the editor closes; a rotation keeps it.
            if (!saving && activity?.isChangingConfigurations != true) {
                recordedPath?.let { File(it).delete() }
                imagePath?.let { File(it).delete() }
            }
        }
    }
    // Leaving the app mid-recording keeps what was recorded so far.
    LifecycleStartEffect(Unit) { onStopOrDispose { recorder.stop()?.let { recordedPath = it } } }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            recordedPath?.let { File(it).delete() }
            recordedPath = null
            if (!recorder.start()) navigator.showMessage(strings.materials("microphoneNeeded"))
        } else {
            navigator.showMessage(strings.materials("microphoneNeeded"))
        }
    }
    fun record() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            recordedPath?.let { File(it).delete() }
            recordedPath = null
            if (!recorder.start()) navigator.showMessage(strings.materials("microphoneNeeded"))
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val copy = withContext(Dispatchers.IO) { runCatching { copyToCache(context, uri) }.getOrNull() }
            if (copy != null) {
                imagePath?.let { File(it).delete() }
                imagePath = copy.path
            }
        }
    }

    fun save() {
        val name = title.trim()
        val message = when {
            name.isEmpty() -> "nameValidation"
            type == MaterialType.Script && text.isBlank() -> "scriptValidation"
            type == MaterialType.Link && url.isBlank() -> "linkValidation"
            type == MaterialType.Image && imagePath == null -> "imageValidation"
            type == MaterialType.LoopTape && recordedPath == null -> "recordingValidation"
            else -> null
        }
        if (message != null) { navigator.showMessage(strings.materials(message)); return }
        saving = true
        scope.launch {
            var fileName: String? = null
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    fileName = when (type) {
                        MaterialType.Image -> File(imagePath!!).let { container.materials.save(it, it.extension.ifEmpty { "jpg" }) }
                        MaterialType.LoopTape -> container.materials.save(File(recordedPath!!), "m4a")
                        else -> null
                    }
                    repository.insertExposureMaterial(
                        ExposureMaterial(
                            type = type.ordinal.toLong(),
                            title = name,
                            text = if (type == MaterialType.Script) text.trim() else null,
                            url = if (type == MaterialType.Link) url.trim() else null,
                            fileName = fileName,
                            linkedHierarchyId = hierarchyId,
                            linkedStepId = stepId,
                            createdAt = DartTimestamp.now(),
                        ),
                    )
                }
            }.isSuccess
            if (!saved) {
                fileName?.let { f -> withContext(Dispatchers.IO) { runCatching { container.materials.delete(f) } } }
                saving = false
                navigator.showMessage(strings.materials("saveError"))
                return@launch
            }
            withContext(Dispatchers.IO) {
                recordedPath?.let { File(it).delete() }
                imagePath?.let { File(it).delete() }
            }
            navigator.back()
            navigator.showMessage(strings.materials("saveSuccess"))
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(navigator.messages) }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(Modifier.padding(padding)) {
            FormPage(strings.string("exposureMaterialEditorTitle", "type" to strings.typeLabel(type)), onBack = navigator::back) {
                LabeledField(strings.materials("titleLabel"), strings.materials("titleHint"), title, minLines = 1) { title = it }
                when (type) {
                    MaterialType.Script -> LabeledField(strings.materials("scriptLabel"), strings.materials("scriptHint"), text, minLines = 5) { text = it }
                    MaterialType.Link -> LabeledField(strings.materials("linkLabel"), "https://…", url, minLines = 1) { url = it }
                    MaterialType.Image -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        imagePath?.let { path ->
                            val bitmap by produceBitmap(File(path), maxSide = 1000)
                            bitmap?.let {
                                Image(
                                    it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(MaterialTheme.shapes.large),
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) {
                            Icon(painterResource(R.drawable.ic_image), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.materials(if (imagePath == null) "pickImage" else "changeImage"))
                        }
                    }
                    MaterialType.LoopTape -> RecorderPanel(
                        recording = recorder.recording,
                        elapsed = recorder.elapsed,
                        recorded = recordedPath?.let(::File),
                        onRecord = ::record,
                        onStop = { recorder.stop()?.let { recordedPath = it } },
                    )
                }
                Button(onClick = ::save, enabled = !saving && !recorder.recording, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    if (saving) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    else Text(strings.materials("saveAction"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** `_recorderPanel`: record, then stop with the seconds counting, then play back or re-record. */
@Composable
private fun RecorderPanel(recording: Boolean, elapsed: Int, recorded: File?, onRecord: () -> Unit, onStop: () -> Unit) {
    val strings = LocalStrings.current
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Keylines.Card), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                recording -> {
                    Text(
                        strings.string("exposureRecordingSeconds", "seconds" to elapsed),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Button(onClick = onStop, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(painterResource(R.drawable.ic_stop), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.materials("stop"))
                    }
                }
                recorded != null -> {
                    LoopTapePlayer(recorded)
                    OutlinedButton(onClick = onRecord, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(painterResource(R.drawable.ic_mic), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.materials("rerecord"))
                    }
                }
                else -> {
                    Text(strings.materials("recorderHint"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRecord, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(painterResource(R.drawable.ic_mic), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.materials("record"))
                    }
                }
            }
        }
    }
}

/**
 * Records AAC in an MPEG-4 container (`.m4a`, as Flutter's `record` package) into the cache
 * folder as `rec_<micros>.m4a`, the name the launch-time sweep looks for.
 */
private class LoopTapeRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var path: String? = null
    private var startedAt = 0L
    var recording by mutableStateOf(false)
        private set
    var elapsed by mutableIntStateOf(0)
        private set
    private var ticker: kotlinx.coroutines.Job? = null

    fun start(): Boolean {
        cancel()
        val file = File(context.cacheDir, "rec_${System.currentTimeMillis() * 1000}.m4a")
        val created = runCatching {
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.path)
            r.prepare()
            r.start()
            r
        }.getOrNull() ?: run { file.delete(); return false }
        recorder = created
        path = file.path
        startedAt = System.currentTimeMillis()
        elapsed = 0
        recording = true
        ticker = kotlinx.coroutines.MainScope().launch {
            while (true) {
                delay(250)
                elapsed = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            }
        }
        return true
    }

    /** Stops and returns the file, or null if nothing usable was recorded. */
    fun stop(): String? {
        val r = recorder ?: return null
        val file = path
        ticker?.cancel()
        recorder = null
        path = null
        recording = false
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        if (!ok) { file?.let { File(it).delete() }; return null }
        return file
    }

    /** Stops and throws the recording away. */
    fun cancel() { stop()?.let { File(it).delete() } }
}

/** Copies a picked image into the cache folder, keeping its type's extension. */
private fun copyToCache(context: Context, uri: Uri): File {
    val mime = context.contentResolver.getType(uri)
    val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.let { if (it == "jpeg") "jpg" else it } ?: "jpg"
    val file = File(context.cacheDir, "picked_${System.currentTimeMillis()}.$ext")
    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input)
        file.outputStream().use { input.copyTo(it) }
    }
    return file
}
