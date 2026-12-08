package com.rookiedev.microwavetools.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.Animatable
import kotlin.math.hypot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.rookiedev.microwavetools.R
import com.rookiedev.microwavetools.libs.Constants
import com.rookiedev.microwavetools.libs.Materials
import com.rookiedev.microwavetools.libs.Substrate
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import com.rookiedev.microwavetools.ui.theme.LocalAccents

/**
 * One screen for every line type: a cross-section diagram, a Dimensions card (solved by
 * Synthesize) and a Parameters card (solved by Analyze), with the two actions pinned at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    vm: CalculatorViewModel,
    onOpenDrawer: (() -> Unit)?,
    compactTopBar: Boolean = false,
    /** Saves the current inputs under the given name. */
    onSave: (String) -> Unit = {},
) {
    val line = vm.line
    val state = vm.state
    val context = LocalContext.current
    var naming by rememberSaveable { mutableStateOf(false) }
    // The header slides away while scrolling down and comes back as soon as you scroll up.
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val focus = LocalFocusManager.current
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var showSweep by rememberSaveable { mutableStateOf(false) }
    var showMaterials by rememberSaveable { mutableStateOf(false) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    // A material value the last calculation rejected would be out of sight, so open its sheet.
    val materialError = MATERIAL_FIELDS.any { state.field(it).error != null }
    LaunchedEffect(materialError) { if (materialError) showMaterials = true }
    val fieldFocus = remember(line) { FieldFocus(line.fields) }
    val imeVisible = WindowInsets.isImeVisible

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val title = @Composable {
                Text(stringResource(line.title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val navigationIcon = @Composable {
                if (onOpenDrawer != null) {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(painterResource(R.drawable.ic_menu), stringResource(R.string.navigation_drawer_open))
                    }
                }
            }
            val actions: @Composable RowScope.() -> Unit = {
                IconButton(onClick = { naming = true }) {
                    Icon(painterResource(R.drawable.ic_bookmark_add), stringResource(R.string.save_design))
                }
                IconButton(onClick = {
                    val text = designSummary(line, state) { context.getString(it) }
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, context.getString(line.title))
                        .putExtra(Intent.EXTRA_TEXT, text)
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_design)))
                }) {
                    Icon(painterResource(R.drawable.ic_share), stringResource(R.string.share_design))
                }
                IconButton(onClick = { confirmReset = true }) {
                    Icon(painterResource(R.drawable.ic_restore_white_24dp), stringResource(R.string.reset))
                }
            }
            // Semi-transparent: content scrolling behind the bar stays faintly visible
            // while the title remains readable.
            val barColors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
            )
            // A single-row bar so it can slide fully out of view; a two-row bar only collapses.
            // On short screens it also steps aside while typing, leaving room for the field.
            AnimatedVisibility(
                visible = !(compactTopBar && imeVisible),
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                TopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        bottomBar = {
            // On short screens the keyboard leaves almost no room, so give the action bar's space
            // to the field being edited; the bar returns when the keyboard closes.
            if (!(compactTopBar && imeVisible)) {
                ActionBar(
                    onSynthesize = { focus.clearFocus(); vm.synthesize() },
                    onAnalyze = { focus.clearFocus(); vm.analyze() },
                )
            }
        },
    ) { padding ->
        // Skip the top inset here and add it inside the scrolling column instead, so the cards
        // start below the header but scroll up behind the transparent bar.
        val layoutDirection = LocalLayoutDirection.current
        // Where the main diagram sits on screen, to know when it has scrolled under the header.
        var viewportTop by remember { mutableFloatStateOf(0f) }
        var viewportHeight by remember { mutableIntStateOf(0) }
        // Where each action's card sits on screen (top, height), so a calculation can center it.
        val cardBounds = remember { mutableMapOf<Action, Pair<Float, Int>>() }
        fun trackCard(action: Action) = Modifier.onGloballyPositioned {
            cardBounds[action] = it.positionInRoot().y to it.size.height
        }
        var diagramBottom by remember { mutableFloatStateOf(Float.MAX_VALUE) }
        var diagramHeight by remember { mutableIntStateOf(0) }
        val headerPx = with(LocalDensity.current) { padding.calculateTopPadding().toPx() }
        val diagramHidden = diagramBottom < viewportTop + headerPx + diagramHeight * 0.5f
        val trackDiagram = Modifier.onGloballyPositioned {
            diagramBottom = it.positionInRoot().y + it.size.height
            diagramHeight = it.size.height
        }
        BoxWithConstraints(
            Modifier
                .padding(
                    start = padding.calculateStartPadding(layoutDirection),
                    end = padding.calculateEndPadding(layoutDirection),
                    bottom = padding.calculateBottomPadding(),
                )
                .onGloballyPositioned {
                    viewportTop = it.positionInRoot().y
                    viewportHeight = it.size.height
                }
                // Keeps content above the keyboard when the action bar (which normally does it) is hidden.
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            val wide = maxWidth >= 720.dp
            val scroll = rememberScrollState()
            val diagram = @Composable {
                Diagram(line, fieldFocus, trackDiagram) {
                    SheetChips(
                        materialError = materialError,
                        resultsReady = state.extras.isNotEmpty(),
                        onMaterials = { focus.clearFocus(); showMaterials = true },
                        onResults = { focus.clearFocus(); showResults = true },
                    )
                }
            }
            val dimensions = @Composable { DimensionsCard(vm, state, fieldFocus, trackCard(Action.SYNTHESIZE)) }
            val parameters = @Composable {
                ParametersCard(vm, state, fieldFocus, trackCard(Action.ANALYZE))
            }
            // After Synthesize or Analyze, scroll the card it filled in to the middle of the visible
            // area (or its top to the top, if it's taller). Only for new runs, not when returning.
            var centeredRun by rememberSaveable { mutableIntStateOf(state.runId) }
            LaunchedEffect(state.runId) {
                if (state.runId == centeredRun) return@LaunchedEffect
                centeredRun = state.runId
                val (top, height) = cardBounds[state.lastAction] ?: return@LaunchedEffect
                val visibleTop = viewportTop + headerPx
                val visibleHeight = viewportHeight - headerPx
                val inset = if (height > visibleHeight) 0f else (visibleHeight - height) / 2f
                scroll.animateScrollBy(top - visibleTop - inset)
            }
            Column(
                Modifier
                    .verticalScroll(scroll)
                    .padding(top = padding.calculateTopPadding())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            diagram()
                            dimensions()
                        }
                        Column(Modifier.weight(1f)) { parameters() }
                    }
                } else {
                    diagram()
                    dimensions()
                    parameters()
                }
                Spacer(Modifier.size(8.dp))
            }

            // Keep the status bar readable when the header has scrolled away.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            )

            // While editing with the main diagram scrolled away, pin a compact copy under the header
            // so the highlight stays in view.
            AnimatedVisibility(
                // Material fields live in a sheet that covers the screen, and aren't on the diagram.
                visible = fieldFocus.focused.let { it != null && it !in MATERIAL_FIELDS } &&
                    diagramHidden && !compactTopBar,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = padding.calculateTopPadding() + 4.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    LineDiagram(
                        line = line,
                        highlight = fieldFocus.focused,
                        onSelect = { fieldFocus.requesters[it]?.requestFocus() },
                        contentDescription = stringResource(R.string.diagram_description, stringResource(line.title)),
                        modifier = Modifier.padding(horizontal = 8.dp),
                        compact = true,
                    )
                }
            }
        }
    }

    if (showMaterials) {
        MaterialsSheet(vm, state, fieldFocus, onDismiss = { focus.clearFocus(); showMaterials = false })
    }

    if (showResults && state.extras.isNotEmpty()) {
        ResultsSheet(
            state,
            onSweep = { showResults = false; showSweep = true },
            onDismiss = { showResults = false },
        )
    }

    val sweepBase = state.lastInputs
    if (showSweep && sweepBase != null) {
        SweepDialog(
            line = line,
            base = sweepBase,
            freqUnit = state.field(FieldId.FREQ).unit,
            perLength = lossUnit(state),
            onDismiss = { showSweep = false },
        )
    }

    if (naming) {
        val title = stringResource(line.title)
        val z0 = state.field(FieldId.Z0).text.trim()
        NameDialog(
            title = stringResource(R.string.save_design),
            initial = if (z0.isEmpty()) title else "$title, $z0 Ω",
            onConfirm = { onSave(it); naming = false },
            onDismiss = { naming = false },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_message)) },
            confirmButton = {
                TextButton(onClick = { vm.reset(); confirmReset = false }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Which field is being edited, and a way to move focus to any field (from the diagram). */
@Stable
private class FieldFocus(fields: List<FieldId>) {
    val requesters = fields.associateWith { FocusRequester() }
    var focused by mutableStateOf<FieldId?>(null)
}

@Composable
private fun Diagram(
    line: LineType,
    focus: FieldFocus,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        LineDiagram(
            line = line,
            highlight = focus.focused,
            onSelect = { focus.requesters[it]?.requestFocus() },
            contentDescription = stringResource(R.string.diagram_description, stringResource(line.title)),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) { footer() }
    }
}

@Composable
private fun DimensionsCard(
    vm: CalculatorViewModel,
    state: CalculatorState,
    focus: FieldFocus,
    modifier: Modifier = Modifier,
) {
    val line = vm.line
    val outputs = vm.outputsOf(Action.SYNTHESIZE)
    SectionCard(
        icon = R.drawable.vt_ruler,
        title = stringResource(R.string.Dim),
        footer = when {
            line == LineType.ECPW -> stringResource(R.string.dim_subtitle_ecpw)
            line.coupled -> stringResource(R.string.dim_subtitle_coupled)
            line.targets.size == 1 -> stringResource(
                R.string.dim_subtitle_single, symbolOf(stringResource(line.labelOf(line.targets[0]))),
            )
            else -> stringResource(R.string.dim_subtitle_pick)
        },
        accent = LocalAccents.current.synthesize,
        reveal = Reveal(state.runId, state.lastAction == Action.SYNTHESIZE, fromBottomStart = true),
        modifier = modifier,
    ) {
        if (line.targets.size > 1) SolveForRow(line, state.target, vm::onTargetChange)
        if (line == LineType.TWP) {
            PresetMenu(
                label = stringResource(R.string.preset_awg),
                items = Materials.wireGauges.map { (awg, d) ->
                    "AWG $awg · ${presetNumber(d * 1e3)} mm" to { vm.applyLength(FieldId.A, d) }
                },
            )
        }
        if (line == LineType.WG) {
            PresetMenu(
                label = stringResource(R.string.preset_wr),
                items = Materials.waveguides.map { wg ->
                    "${wg.name} · ${presetNumber(wg.bandLow / 1e9)}–${presetNumber(wg.bandHigh / 1e9)} GHz" to
                        { vm.applyWaveguide(wg.a, wg.b) }
                },
            )
        }
        for (id in line.dimensions) {
            FieldRow(
                vm = vm,
                id = id,
                fieldFocus = focus,
                field = state.field(id),
                solvedBy = if (id in outputs) Action.SYNTHESIZE else null,
                flash = id in state.updated,
                runId = state.runId,
            )
        }
    }
}

/** Which dimension Synthesize solves for, as one segmented control rather than a radio per row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SolveForRow(line: LineType, target: FieldId?, onChange: (FieldId) -> Unit) {
    val accents = LocalAccents.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.solve_for_label),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        SingleChoiceSegmentedButtonRow {
            line.targets.forEachIndexed { i, id ->
                val label = stringResource(line.labelOf(id))
                val description = stringResource(R.string.solve_for, label)
                SegmentedButton(
                    selected = target == id,
                    onClick = { onChange(id) },
                    shape = SegmentedButtonDefaults.itemShape(i, line.targets.size),
                    colors = SegmentedButtonDefaults.colors(activeContainerColor = accents.synthesizeContainer),
                    modifier = Modifier.semantics { contentDescription = description },
                ) { Text(symbolOf(label)) }
            }
        }
    }
}

/** The symbol in a field label's parentheses: "(W) Metal Width" gives "W". */
private fun symbolOf(label: String): String =
    Regex("""^\(([^)]*)\)""").find(label)?.groupValues?.get(1) ?: label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParametersCard(
    vm: CalculatorViewModel,
    state: CalculatorState,
    focus: FieldFocus,
    modifier: Modifier = Modifier,
) {
    val line = vm.line
    val anaOutputs = vm.outputsOf(Action.ANALYZE)
    SectionCard(
        icon = R.drawable.vt_wave,
        title = stringResource(R.string.Par),
        footer = stringResource(R.string.par_subtitle),
        accent = LocalAccents.current.analyze,
        reveal = Reveal(state.runId, state.lastAction == Action.ANALYZE, fromBottomStart = false),
        modifier = modifier,
    ) {
        if (line.coupled) {
            Text(
                stringResource(R.string.synthesize_from),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.useZ0k,
                    onClick = { vm.onModeChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.mode_z0k)) }
                SegmentedButton(
                    selected = !state.useZ0k,
                    onClick = { vm.onModeChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.mode_z0eo)) }
            }
        }
        for (id in line.parameters) {
            FieldRow(
                vm = vm,
                id = id,
                fieldFocus = focus,
                field = state.field(id),
                solvedBy = if (id in anaOutputs) Action.ANALYZE else null,
                flash = id in state.updated,
                runId = state.runId,
            )
        }
    }
}

/** A bottom sheet with the same header as the cards, for content kept off the main screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoSheet(
    icon: Int,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val accent = MaterialTheme.colorScheme.tertiary
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = accent)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaterialsSheet(vm: CalculatorViewModel, state: CalculatorState, focus: FieldFocus, onDismiss: () -> Unit) {
    val line = vm.line
    var showSubstrates by rememberSaveable { mutableStateOf(false) }
    InfoSheet(
        icon = R.drawable.vt_layers,
        title = stringResource(R.string.materials_title),
        subtitle = stringResource(R.string.materials_subtitle),
        onDismiss = onDismiss,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { showSubstrates = true }, label = { Text(stringResource(R.string.preset_substrate)) })
            PresetMenu(
                label = stringResource(R.string.preset_metal),
                items = Metal.entries.map { m ->
                    "${stringResource(m.label)} · ${presetNumber(m.msPerM)} MS/m" to { vm.applyMetal(m) }
                },
            )
            if (FieldId.T in line.fields) {
                PresetMenu(
                    label = stringResource(R.string.preset_copper),
                    items = Materials.copperWeights.map { (name, t) ->
                        "$name · ${presetNumber(t * 1e6)} µm" to { vm.applyThickness(t) }
                    },
                )
            }
        }
        for (id in MATERIAL_FIELDS) {
            FieldRow(
                vm = vm,
                id = id,
                fieldFocus = focus,
                field = state.field(id),
                solvedBy = null,
                flash = false,
                runId = state.runId,
            )
        }
    }
    if (showSubstrates) {
        val hUnit = if (FieldId.H in line.fields) state.field(FieldId.H).unit else null
        SubstrateDialog(
            heightUnit = hUnit,
            onPick = { sub, h -> vm.applySubstrate(sub.er, sub.lossTangent, h); showSubstrates = false },
            onDismiss = { showSubstrates = false },
        )
    }
}

/** A chip that opens a menu of presets. */
@Composable
private fun PresetMenu(label: String, items: List<Pair<String, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(onClick = { expanded = true }, label = { Text(label) })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for ((text, action) in items) {
                DropdownMenuItem(text = { Text(text) }, onClick = { action(); expanded = false })
            }
        }
    }
}

/** Lists substrate presets; tapping a thickness also sets H (shown in [heightUnit], or hidden when null). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubstrateDialog(heightUnit: String?, onPick: (Substrate, Double?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.presets_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.presets_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                for (sub in Materials.substrates) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onPick(sub, null) }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(sub.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.preset_values, presetNumber(sub.er), presetNumber(sub.lossTangent)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (heightUnit != null && sub.thicknesses.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (h in sub.thicknesses) {
                                SuggestionChip(
                                    onClick = { onPick(sub, h) },
                                    label = { Text("${presetNumber(Constants.meter2others(h, heightUnit))} $heightUnit") },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_presets)) } },
    )
}

/** εeff and losses from the last calculation; loss per length follows L's unit (dB/in for mil, else dB/cm). */
@Composable
private fun ResultsSheet(state: CalculatorState, onSweep: () -> Unit, onDismiss: () -> Unit) {
    InfoSheet(
        icon = R.drawable.vt_chart,
        title = stringResource(R.string.results_title),
        subtitle = stringResource(R.string.results_subtitle),
        onDismiss = onDismiss,
    ) {
        for ((out, value) in state.extras.entries.sortedBy { it.key.ordinal }) {
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(out.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(formatOutput(out, value, state), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            FilledTonalButton(onClick = onSweep) {
                Icon(painterResource(R.drawable.vt_chart), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sweep_button))
            }
        }
    }
}

/**
 * A result with its unit, as shown in the Results sheet and shared summaries. Per-length values
 * follow L's unit (per inch for mil, else per cm); frequencies follow the frequency field.
 */
internal fun formatOutput(out: Output, value: Double, state: CalculatorState): String {
    val (scale, perLength) = lossUnit(state)
    val lUnit = state.fields[FieldId.L]?.unit ?: "mm"
    val delayPer = if (lUnit == "mil") "ps/in" else "ps/cm"
    val fUnit = state.fields[FieldId.FREQ]?.unit ?: "GHz"
    val (shown, unit) = when (out.unit) {
        OutputUnit.NONE -> value to ""
        OutputUnit.DB_PER_LENGTH -> value * scale to perLength
        OutputUnit.DB -> value to "dB"
        OutputUnit.LENGTH -> Constants.meter2others(value, lUnit) to lUnit
        OutputUnit.DELAY_PER_LENGTH -> value * 1e12 * scale to delayPer
        OutputUnit.MICRONS -> value * 1e6 to "µm"
        OutputUnit.FREQUENCY -> value / Constants.value2Hz(1.0, fUnit) to fUnit
        OutputUnit.OHMS -> value to "Ω"
    }
    return "${resultNumber(shown)} $unit".trim()
}

/** Loss per length follows L's unit: dB/in for mil, else dB/cm. Returns (scale from per-metre, label). */
internal fun lossUnit(state: CalculatorState): Pair<Double, String> =
    if (state.fields[FieldId.L]?.unit == "mil") 0.0254 to "dB/in" else 0.01 to "dB/cm"

/** Four significant digits for read-only results. */
internal fun resultNumber(v: Double): String =
    if (v == 0.0) "0" else BigDecimal(v).round(MathContext(4)).stripTrailingZeros().let {
        if (abs(v) >= 1e-4 && abs(v) < 1e7) it.toPlainString() else it.toString()
    }

/** Up to six significant digits, as preset values are filled into fields. */
private fun presetNumber(v: Double): String =
    BigDecimal.valueOf(v).round(MathContext(6)).stripTrailingZeros().toPlainString()

/** When and where a card plays its reveal animation. */
private data class Reveal(val runId: Int, val active: Boolean, val fromBottomStart: Boolean)

@Composable
private fun SectionCard(
    icon: Int,
    title: String,
    footer: String,
    accent: Color,
    reveal: Reveal,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // Circular reveal from the original app: a circle of the action's color grows from a
    // corner across the card while fading out.
    val progress = remember { Animatable(1f) }
    LaunchedEffect(reveal.runId) {
        if (reveal.active && reveal.runId > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 450, easing = LinearEasing))
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .fillMaxWidth()
            .clip(CardDefaults.shape)
            .drawWithContent {
                drawContent()
                val p = progress.value
                if (p < 1f) {
                    val origin = if (reveal.fromBottomStart) Offset(0f, size.height) else Offset(size.width, 0f)
                    drawCircle(
                        color = accent,
                        radius = hypot(size.width, size.height) * FastOutSlowInEasing.transform(p),
                        center = origin,
                        alpha = 1f - p * p,
                    )
                }
            },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // A small header so the tinted values and the result flash carry the color; the
            // explanation sits quietly underneath the fields.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A value field plus its unit. Fields the chosen action will fill in are tinted with that
 * action's color; after a calculation the updated fields briefly flash.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldRow(
    vm: CalculatorViewModel,
    id: FieldId,
    fieldFocus: FieldFocus,
    field: FieldState,
    solvedBy: Action?,
    flash: Boolean,
    runId: Int,
) {
    val accents = LocalAccents.current
    val accent = when (solvedBy) {
        Action.SYNTHESIZE -> accents.synthesize
        Action.ANALYZE -> accents.analyze
        null -> null
    }
    val flashColor = when (solvedBy) {
        Action.SYNTHESIZE -> accents.synthesizeContainer
        Action.ANALYZE -> accents.analyzeContainer
        null -> MaterialTheme.colorScheme.secondaryContainer
    }
    // Fade the highlight's alpha (not toward Color.Transparent, which would pass through grey).
    val flashAlpha = remember { Animatable(0f) }
    LaunchedEffect(runId) {
        if (flash && runId > 0) {
            flashAlpha.snapTo(1f)
            flashAlpha.animateTo(0f, tween(durationMillis = 900))
        }
    }
    val containerColor = flashColor.copy(alpha = flashAlpha.value)

    val focus = LocalFocusManager.current
    val colors = if (accent != null) {
        OutlinedTextFieldDefaults.colors(
            focusedTextColor = accent, unfocusedTextColor = accent,
            focusedBorderColor = accent, unfocusedBorderColor = accent.copy(alpha = 0.6f),
            focusedLabelColor = accent, unfocusedLabelColor = accent,
            focusedContainerColor = containerColor, unfocusedContainerColor = containerColor,
        )
    } else {
        OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor, unfocusedContainerColor = containerColor,
        )
    }

    OutlinedTextField(
        value = field.text,
        onValueChange = { vm.onTextChange(id, it) },
        label = { Text(stringResource(vm.line.labelOf(id)), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = id.unitKind.suffix?.let { { Text(it) } },
        trailingIcon = if (!id.unitKind.selectable) null else {
            {
                UnitMenu(
                    units = id.unitKind.choices,
                    selected = field.unit,
                    onSelect = { vm.onUnitChange(id, it) },
                )
            }
        },
        isError = field.error != null,
        supportingText = field.error?.let { { Text(stringResource(it)) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = colors,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(fieldFocus.requesters.getValue(id))
            .onFocusChanged {
                if (it.isFocused) fieldFocus.focused = id
                else if (fieldFocus.focused == id) fieldFocus.focused = null
            },
    )
}

/** The field's unit as a compact menu button inside the field, in place of a second outlined box. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitMenu(units: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val description = "${stringResource(R.string.unit)}, $selected"
    Box {
        TextButton(
            onClick = { expanded = true },
            contentPadding = PaddingValues(start = 12.dp, end = 4.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            Text(selected)
            ExposedDropdownMenuDefaults.TrailingIcon(expanded)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (u in units) {
                DropdownMenuItem(text = { Text(u) }, onClick = { onSelect(u); expanded = false })
            }
        }
    }
}

@Composable
private fun ActionBar(onSynthesize: () -> Unit, onAnalyze: () -> Unit) {
    val accents = LocalAccents.current
    Surface(tonalElevation = 3.dp, shadowElevation = 3.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                // Sit above the keyboard when it is open, otherwise above the navigation bar.
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = onSynthesize,
                colors = ButtonDefaults.buttonColors(containerColor = accents.synthesize, contentColor = accents.onSynthesize),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
            ) {
                Icon(painterResource(R.drawable.ic_arrow_upward), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.Syn_button))
            }
            Button(
                onClick = onAnalyze,
                colors = ButtonDefaults.buttonColors(containerColor = accents.analyze, contentColor = accents.onAnalyze),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp),
            ) {
                Icon(painterResource(R.drawable.ic_arrow_downward), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.Ana_button))
            }
        }
    }
}

/** Opens the loss inputs and the extra results, kept in sheets so the screen stays short. */
@Composable
private fun SheetChips(
    materialError: Boolean,
    resultsReady: Boolean,
    onMaterials: () -> Unit,
    onResults: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val errorColor = MaterialTheme.colorScheme.error
        AssistChip(
            onClick = onMaterials,
            label = { Text(stringResource(R.string.materials_title)) },
            leadingIcon = {
                Icon(
                    painterResource(R.drawable.vt_layers),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            colors = if (materialError) {
                AssistChipDefaults.assistChipColors(labelColor = errorColor, leadingIconContentColor = errorColor)
            } else {
                AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.tertiary)
            },
            border = if (materialError) AssistChipDefaults.assistChipBorder(true, borderColor = errorColor) else
                AssistChipDefaults.assistChipBorder(true),
            modifier = Modifier.weight(1f),
        )
        AssistChip(
            onClick = onResults,
            enabled = resultsReady,
            label = { Text(stringResource(R.string.results_title)) },
            leadingIcon = {
                Icon(
                    painterResource(R.drawable.vt_chart),
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
            colors = AssistChipDefaults.assistChipColors(leadingIconContentColor = MaterialTheme.colorScheme.tertiary),
            modifier = Modifier.weight(1f),
        )
    }
}
