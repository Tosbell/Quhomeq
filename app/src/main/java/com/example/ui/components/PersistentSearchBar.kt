package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppRepository
import com.example.model.CustomAppIconSpec
import com.example.model.IconPackStyle
import com.example.model.IconShape
import com.example.model.InstalledApp
import com.example.model.QuickSystemAction
import com.example.model.UniversalSearchEngine
import com.example.model.computeDuplicateAppTags
import com.example.ui.theme.LocalQuietSemanticColors

@Composable
fun PersistentSearchDock(
    query: String,
    isFocused: Boolean,
    isBottomDocked: Boolean,
    filteredApps: List<InstalledApp>,
    quickActions: List<QuickSystemAction>,
    appRepository: AppRepository,
    iconPackStyle: IconPackStyle,
    iconShape: IconShape,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onExecuteQuickAction: (QuickSystemAction) -> Unit,
    modifier: Modifier = Modifier,
    customAppIcons: Map<String, CustomAppIconSpec> = emptyMap(),
    widthFraction: Float = 1.0f,
    heightDp: Int = 44,
    isTranslucentGlass: Boolean = false
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val mathResult = remember(query) { UniversalSearchEngine.evaluateMathQuery(query) }
    val showResults = isFocused || query.isNotBlank()
    val submitTopSearchResult: () -> Unit = {
        val topApp = filteredApps.firstOrNull()
        val topAction = quickActions.firstOrNull()
        when {
            topApp != null -> {
                focusManager.clearFocus()
                onLaunchApp(topApp)
            }
            topAction != null -> {
                focusManager.clearFocus()
                onExecuteQuickAction(topAction)
            }
            mathResult != null -> {
                clipboard.setText(AnnotatedString(mathResult))
                focusManager.clearFocus()
            }
        }
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isBottomDocked) {
            SearchResultsDropdown(
                visible = showResults,
                query = query,
                mathResult = mathResult,
                filteredApps = filteredApps,
                quickActions = quickActions,
                appRepository = appRepository,
                iconPackStyle = iconPackStyle,
                iconShape = iconShape,
                onLaunchApp = {
                    focusManager.clearFocus()
                    onLaunchApp(it)
                },
                onExecuteQuickAction = {
                    focusManager.clearFocus()
                    onExecuteQuickAction(it)
                },
                onCopyMathResult = { res ->
                    clipboard.setText(AnnotatedString(res))
                },
                customAppIcons = customAppIcons
            )
        }

        val clampedWidth = widthFraction.coerceIn(0.50f, 1.0f)
        val clampedHeight = heightDp.coerceIn(34, 64)
        val pillShape = RoundedCornerShape((clampedHeight / 2).dp)
        val isCompactBar = clampedHeight <= 42

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .pointerInput(Unit) {
                    detectTapGestures {
                        try {
                            focusRequester.requestFocus()
                        } catch (_: Exception) {
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val semanticColors = LocalQuietSemanticColors.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth(clampedWidth)
                    .height(clampedHeight.dp)
                    .testTag("persistent_search_bar"),
                shape = pillShape,
                color = if (isTranslucentGlass) {
                    semanticColors.glassSurface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                },
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isFocused) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            } else if (isTranslucentGlass) {
                                semanticColors.glassBorder
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = pillShape
                        )
                        .padding(horizontal = if (isCompactBar) 12.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_hint),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (isCompactBar) 17.dp else 20.dp)
                    )

                    Spacer(Modifier.width(if (isCompactBar) 8.dp else 12.dp))

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = if (clampedWidth < 0.85f) "Search apps…" else stringResource(R.string.search_hint),
                                style = if (isCompactBar) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = (if (isCompactBar) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { submitTopSearchResult() },
                                onGo = { submitTopSearchResult() },
                                onDone = { submitTopSearchResult() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input_field")
                                .focusRequester(focusRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused != isFocused) {
                                        onFocusChange(state.isFocused)
                                    }
                                }
                        )
                    }

                    if (mathResult != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { clipboard.setText(AnnotatedString(mathResult)) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("search_math_chip")
                        ) {
                            Text(
                                text = "= $mathResult",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    if (query.isNotEmpty() || isFocused) {
                        Box(
                            modifier = Modifier
                                .requiredSize(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (query.isNotEmpty()) {
                                        onQueryChange("")
                                    } else {
                                        focusManager.clearFocus()
                                        onFocusChange(false)
                                    }
                                }
                                .testTag("search_clear_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.search_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!isBottomDocked) {
            SearchResultsDropdown(
                visible = showResults,
                query = query,
                mathResult = mathResult,
                filteredApps = filteredApps,
                quickActions = quickActions,
                appRepository = appRepository,
                iconPackStyle = iconPackStyle,
                iconShape = iconShape,
                onLaunchApp = {
                    focusManager.clearFocus()
                    onLaunchApp(it)
                },
                onExecuteQuickAction = {
                    focusManager.clearFocus()
                    onExecuteQuickAction(it)
                },
                onCopyMathResult = { res ->
                    clipboard.setText(AnnotatedString(res))
                },
                customAppIcons = customAppIcons
            )
        }
    }
}

@Composable
private fun SearchResultsDropdown(
    visible: Boolean,
    query: String,
    mathResult: String?,
    filteredApps: List<InstalledApp>,
    quickActions: List<QuickSystemAction>,
    appRepository: AppRepository,
    iconPackStyle: IconPackStyle,
    iconShape: IconShape,
    onLaunchApp: (InstalledApp) -> Unit,
    onExecuteQuickAction: (QuickSystemAction) -> Unit,
    onCopyMathResult: (String) -> Unit,
    customAppIcons: Map<String, CustomAppIconSpec> = emptyMap()
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp)
                .testTag("search_results_panel"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            val duplicateTags = remember(filteredApps) { computeDuplicateAppTags(filteredApps) }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(vertical = 8.dp)
            ) {
                if (mathResult != null) {
                    item(key = "math_result") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyMathResult(mathResult) }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("search_math_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Offline Calculator",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Tap to copy result",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "= $mathResult",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                if (quickActions.isNotEmpty()) {
                    items(quickActions, key = { "qa_${it.id}" }) { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onExecuteQuickAction(action) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .minimumInteractiveComponentSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = action.title,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = action.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                val appsToShow = if (query.isBlank()) filteredApps.take(6) else filteredApps.take(12)
                items(appsToShow, key = { it.componentKey }) { app ->
                    val dupTag = duplicateTags[app.componentKey]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .minimumInteractiveComponentSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconAvatar(
                            app = app,
                            appRepository = appRepository,
                            style = iconPackStyle,
                            shape = iconShape,
                            size = 32.dp,
                            customIcon = customAppIcons[app.packageName]
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (dupTag != null) {
                                Text(
                                    text = dupTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (appsToShow.isEmpty() && quickActions.isEmpty() && mathResult == null) {
                    item(key = "empty_search") {
                        Text(
                            text = "No matching apps or offline actions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}
