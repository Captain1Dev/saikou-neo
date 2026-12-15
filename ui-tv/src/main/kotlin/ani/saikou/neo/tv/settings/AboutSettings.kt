package ani.saikou.neo.tv.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import ani.saikou.neo.shared.legal.LegalBlock
import ani.saikou.neo.shared.legal.LegalDocument
import ani.saikou.neo.shared.legal.legalBlocks
import ani.saikou.neo.tv.R
import ani.saikou.neo.tv.theme.NeoTheme
import ani.saikou.neo.tv.ui.remembersFocus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings > About (#724): the installed [version], where the code is, and the documents the APK carries, each read
 * with [read], which gives null when the document can't be read.
 */
class About(
    val version: String = "",
    val read: suspend (LegalDocument) -> String? = { null },
)

internal const val ABOUT_VERSION_TAG = "about-version"
internal const val ABOUT_SOURCE_TAG = "about-source"
internal const val ABOUT_READER_TAG = "about-reader"

internal fun aboutDocumentTag(document: LegalDocument) = "about-${document.name.lowercase()}"

/** Where Right from the category goes: Version, the first row. */
internal class AboutUi {
    val first = FocusRequester()
}

private const val SOURCE_CODE = "github.com/kemuriXD/saikou-neo"

@get:StringRes
internal val LegalDocument.title: Int
    get() =
        when (this) {
            LegalDocument.PRIVACY -> R.string.about_privacy
            LegalDocument.DISCLAIMER -> R.string.about_disclaimer
            LegalDocument.NOTICES -> R.string.about_notices
            LegalDocument.LICENCE -> R.string.about_licence
        }

@get:StringRes
private val LegalDocument.help: Int
    get() =
        when (this) {
            LegalDocument.PRIVACY -> R.string.about_privacy_help
            LegalDocument.DISCLAIMER -> R.string.about_disclaimer_help
            LegalDocument.NOTICES -> R.string.about_notices_help
            LegalDocument.LICENCE -> R.string.about_licence_help
        }

/**
 * The installed version and where the code is, then a row for each document, which [onOpen] opens to read. Left goes
 * back to [category].
 */
@Composable
internal fun AboutPane(
    about: About,
    ui: AboutUi,
    category: FocusRequester,
    onOpen: (LegalDocument) -> Unit,
) {
    val colors = NeoTheme.colors
    val toCategory = Modifier.focusProperties { left = category }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(bottom = NeoTheme.dimensions.safeY),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.settings_about_intro),
            style = Body,
            color = colors.textMuted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        // Version and Source code only say something, so selecting them does nothing and they have no arrow.
        NavRow(
            stringResource(R.string.about_version),
            stringResource(R.string.about_version_help),
            about.version,
            ABOUT_VERSION_TAG,
            onClick = {},
            modifier = toCategory.focusRequester(ui.first).remembersFocus(ABOUT_VERSION_TAG),
            chevron = false,
        )
        NavRow(
            stringResource(R.string.about_source),
            stringResource(R.string.about_source_help, SOURCE_CODE),
            "",
            ABOUT_SOURCE_TAG,
            onClick = {},
            modifier = toCategory.remembersFocus(ABOUT_SOURCE_TAG),
            chevron = false,
        )
        LegalDocument.entries.forEach { document ->
            val tag = aboutDocumentTag(document)
            NavRow(
                stringResource(document.title),
                stringResource(document.help),
                "",
                tag,
                onClick = { onOpen(document) },
                modifier = toCategory.remembersFocus(tag),
            )
        }
    }
}

private val ReaderTop = 54.dp
private val ReaderWidth = 680.dp

// One press moves about four lines, keeping some of the last screen in view, as in the synopsis reader.
private val ScrollStep = 88.dp

/**
 * [document] on a page of its own, under its [title], read with [read]. Up and down scroll; Back closes with
 * [onClose].
 */
@Composable
internal fun LegalReader(
    document: LegalDocument,
    read: suspend (LegalDocument) -> String?,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val colors = NeoTheme.colors
    val dimensions = NeoTheme.dimensions
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { ScrollStep.toPx() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // Null while it's read, then the blocks, which are empty if it couldn't be.
    val blocks by produceState<List<LegalBlock>?>(null, document) {
        value = withContext(Dispatchers.IO) { read(document)?.let(::legalBlocks).orEmpty() }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(colors.ink)
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                val by =
                    when (event.key) {
                        Key.DirectionDown -> step
                        Key.DirectionUp -> -step
                        else -> return@onPreviewKeyEvent false
                    }
                if (event.type == KeyEventType.KeyDown) scope.launch { scroll.animateScrollBy(by) }
                true
            }.focusable()
            .testTag(ABOUT_READER_TAG)
            .verticalScroll(scroll)
            .padding(start = dimensions.gridMargin, top = ReaderTop, bottom = dimensions.safeY),
        verticalArrangement = Arrangement.spacedBy(dimensions.space2),
    ) {
        val width = Modifier.width(ReaderWidth)
        Text(stringResource(document.title), style = NeoTheme.typography.titleLarge, color = colors.paper, modifier = width)
        val shown = blocks
        when {
            // Still being read.
            shown == null -> {}

            shown.isEmpty() -> {
                Text(
                    stringResource(R.string.about_unreadable),
                    style = NeoTheme.typography.body,
                    color = colors.textMuted,
                    modifier = width,
                )
            }

            // The document's own title is the page's, so it isn't shown twice.
            else -> {
                shown.forEachIndexed { index, block ->
                    if (index > 0 || block !is LegalBlock.Heading || block.level != 1) Block(block, width)
                }
            }
        }
    }
}

@Composable
private fun Block(
    block: LegalBlock,
    width: Modifier,
) {
    val colors = NeoTheme.colors
    val dimensions = NeoTheme.dimensions
    when (block) {
        is LegalBlock.Heading -> {
            Text(block.text, style = NeoTheme.typography.title, color = colors.paper, modifier = width.padding(top = dimensions.space2))
        }

        is LegalBlock.Paragraph -> {
            Text(block.text, style = NeoTheme.typography.body, color = colors.paper, modifier = width)
        }

        is LegalBlock.Item -> {
            Row(width, horizontalArrangement = Arrangement.spacedBy(dimensions.space2)) {
                Text("•", style = NeoTheme.typography.body, color = colors.textMuted)
                Text(block.text, style = NeoTheme.typography.body, color = colors.paper)
            }
        }

        // A table's columns don't fit a TV's reading width, so each row reads as one line, the header fainter.
        is LegalBlock.Row -> {
            Text(
                block.cells.joinToString(" · "),
                style = if (block.header) NeoTheme.typography.overline else NeoTheme.typography.body,
                color = if (block.header) colors.textFaint else colors.paper,
                modifier = width,
            )
        }
    }
}
