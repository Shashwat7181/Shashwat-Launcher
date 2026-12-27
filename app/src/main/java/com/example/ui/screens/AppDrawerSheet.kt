package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import com.example.data.model.AppCategory
import com.example.data.model.AppInfo
import com.example.data.model.AppShortcutItem
import com.example.ui.components.AppContextPopup
import com.example.ui.components.AppIconView
import com.example.ui.components.FluentGlassSurface
import com.example.ui.components.FluentPillShape
import com.example.ui.components.PopupExtraAction
import com.example.ui.theme.FluentTheme
import com.example.ui.viewmodel.DrawerSortMode
import com.example.ui.viewmodel.LauncherUiState
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.example.util.ContactSearchHelper
import com.example.util.MathEvaluator
import com.example.util.SystemControls
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ALPHABET = ('A'..'Z').map { it.toString() } + "#"

private enum class DrawerContentMode {
  FULL_DRAWER,
  FOCUSED_SUGGESTIONS,
  SEARCH_RESULTS,
}

/**
 * Full-height Fluent Acrylic App Drawer with instant search, recent apps strip,
 * A–Z fast-scroller rail + floating 48.dp preview bubble, and app long-press actions.
 */
@Composable
fun AppDrawerSheet(
  state: LauncherUiState,
  onQueryChange: (String) -> Unit,
  onCategorySelect: (AppCategory) -> Unit,
  onSortModeChange: (DrawerSortMode) -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onLaunchShortcut: (String, String) -> Unit,
  onPinShortcutToHome: (AppShortcutItem) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onPinToHome: (String) -> Unit,
  onPinToDock: (String) -> Unit,
  onHideApp: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  isOpen: Boolean = true,
  onDismissImmediate: () -> Unit = onDismiss,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val acrylic = FluentTheme.acrylic
  val prefs = state.preferences
  val scope = rememberCoroutineScope()
  val gridState = rememberLazyGridState()
  val focusRequester = remember { FocusRequester() }
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current

  val contactsPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted && state.searchQuery.isNotBlank()) {
        onQueryChange(state.searchQuery)
      }
    }

  val quickMathResult =
    remember(state.searchQuery) { MathEvaluator.evaluateFormatted(state.searchQuery) }

  var isSearchFocused by remember { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var activeContextApp by remember { mutableStateOf<AppInfo?>(null) }
  var activeContextAnchor by remember { mutableStateOf<Rect?>(null) }
  val itemCoordsMap = remember { mutableMapOf<String, LayoutCoordinates>() }
  var railHeightPx by remember { mutableFloatStateOf(1f) }
  var activeScrubLetter by remember { mutableStateOf<String?>(null) }
  var activeScrubY by remember { mutableFloatStateOf(0f) }
  val bubbleScale = remember { Animatable(0f) }
  val bubbleOffsetX = remember { Animatable(24f) }

  LaunchedEffect(activeScrubLetter) {
    if (activeScrubLetter != null) {
      val wasHidden = bubbleScale.value < 0.1f
      if (wasHidden) {
        bubbleScale.snapTo(0f)
        bubbleOffsetX.snapTo(20f)
        launch {
          bubbleOffsetX.animateTo(
            targetValue = -10f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
          )
        }
        bubbleScale.animateTo(
          targetValue = 1.15f,
          animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        )
        bubbleScale.animateTo(
          targetValue = 1.0f,
          animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        )
      } else {
        bubbleScale.snapTo(1.15f)
        bubbleScale.animateTo(
          targetValue = 1.0f,
          animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        )
      }
    } else {
      launch {
        bubbleOffsetX.animateTo(
          targetValue = 18f,
          animationSpec = tween(durationMillis = 120),
        )
      }
      bubbleScale.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 130),
      )
    }
  }

  val contentMode =
    when {
      state.searchQuery.isNotEmpty() -> DrawerContentMode.SEARCH_RESULTS
      isSearchFocused -> DrawerContentMode.FOCUSED_SUGGESTIONS
      else -> DrawerContentMode.FULL_DRAWER
    }

  val exitSearchMode: () -> Unit = {
    onQueryChange("")
    isSearchFocused = false
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  val topSuggestedApps =
    remember(state.recentApps, state.frequentApps, state.allApps, prefs.hiddenApps) {
      val hidden = prefs.hiddenApps
      buildList {
        val seen = mutableSetOf<String>()
        (state.recentApps + state.frequentApps + state.allApps).forEach { app ->
          if (size < 4 && app.packageName !in hidden && seen.add(app.packageName)) {
            add(app)
          }
        }
      }
    }

  BackHandler(enabled = isOpen && (isSearchFocused || state.searchQuery.isNotEmpty())) {
    exitSearchMode()
  }

  LaunchedEffect(isOpen, state.focusSearchOnOpen) {
    if (isOpen && state.focusSearchOnOpen) {
      isSearchFocused = true
      delay(80L)
      focusRequester.requestFocus()
      keyboardController?.show()
    } else if (!isOpen) {
      showOverflowMenu = false
      activeContextApp = null
      activeContextAnchor = null
      activeScrubLetter = null
      if (isSearchFocused || state.searchQuery.isNotEmpty()) {
        isSearchFocused = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
      }
    }
  }

  val letterIndexMap =
    remember(state.visibleApps) {
      buildMap<String, Int> {
        state.visibleApps.forEachIndexed { idx, app ->
          val ch = app.label.trim().firstOrNull()?.uppercaseChar()
          val key = if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
          if (!containsKey(key)) put(key, idx)
        }
      }
    }

  val jumpToLetter: (String) -> Unit = { letter ->
    val targetIdx = letterIndexMap[letter]
    if (targetIdx != null) {
      scope.launch { gridState.scrollToItem(targetIdx) }
    }
  }

  var isDismissing by remember { mutableStateOf(false) }
  var drawerHeightPx by remember { mutableFloatStateOf(1f) }
  val pullOffsetPx = remember { mutableFloatStateOf(0f) }
  var activePullAnimJob by remember { mutableStateOf<Job?>(null) }
  val flingCloseVelocityPx = remember(density) { with(density) { 600.dp.toPx() } }

  LaunchedEffect(isOpen) {
    if (isOpen) {
      activePullAnimJob?.cancel()
      activePullAnimJob = null
      pullOffsetPx.floatValue = 0f
      isDismissing = false
    }
  }

  val cancelPullAnim: () -> Unit = {
    activePullAnimJob?.cancel()
    activePullAnimJob = null
  }

  val settleOrDismiss: (Float) -> Unit = { velocityY ->
    if (!isDismissing) {
      val currentOffset = pullOffsetPx.floatValue
      val distanceThreshold = drawerHeightPx * 0.20f
      val shouldClose = velocityY > flingCloseVelocityPx || currentOffset > distanceThreshold
      if (shouldClose) {
        isDismissing = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        cancelPullAnim()
        activePullAnimJob =
          scope.launch {
            try {
              animate(
                initialValue = currentOffset,
                targetValue = drawerHeightPx.coerceAtLeast(currentOffset + 1f),
                initialVelocity = velocityY.coerceAtLeast(0f),
                animationSpec =
                  spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium,
                  ),
              ) { value, _ ->
                pullOffsetPx.floatValue = value
              }
              onDismissImmediate()
            } finally {
              isDismissing = false
            }
          }
      } else if (currentOffset > 0f) {
        cancelPullAnim()
        activePullAnimJob =
          scope.launch {
            animate(
              initialValue = currentOffset,
              targetValue = 0f,
              initialVelocity = velocityY,
              animationSpec =
                spring(
                  dampingRatio = 0.85f,
                  stiffness = Spring.StiffnessMedium,
                ),
            ) { value, _ ->
              pullOffsetPx.floatValue = value
            }
          }
      }
    }
  }

  val isContentAtTop: () -> Boolean = {
    contentMode != DrawerContentMode.FULL_DRAWER ||
      (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0)
  }

  val drawerNestedScrollConnection =
    remember(flingCloseVelocityPx, contentMode) {
      object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
          if (isDismissing) return Offset.Zero
          val current = pullOffsetPx.floatValue
          // Push drawer back toward top before scrolling inner grid
          if (current > 0f && available.y < 0f) {
            cancelPullAnim()
            val consumedY = maxOf(available.y, -current)
            pullOffsetPx.floatValue = (current + consumedY).coerceAtLeast(0f)
            return Offset(0f, consumedY)
          }
          // When grid is at the very top and user drags downward, consume 100% into drawer offset
          if (source == NestedScrollSource.UserInput && available.y > 0f && (isContentAtTop() || current > 0f)) {
            cancelPullAnim()
            pullOffsetPx.floatValue = (current + available.y).coerceAtLeast(0f)
            return Offset(0f, available.y)
          }
          return Offset.Zero
        }

        override fun onPostScroll(
          consumed: Offset,
          available: Offset,
          source: NestedScrollSource,
        ): Offset {
          if (isDismissing) return Offset.Zero
          if (source == NestedScrollSource.UserInput && available.y > 0f) {
            val current = pullOffsetPx.floatValue
            if (isContentAtTop() || current > 0f) {
              cancelPullAnim()
              pullOffsetPx.floatValue = (current + available.y).coerceAtLeast(0f)
              return Offset(0f, available.y)
            }
          }
          return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
          val current = pullOffsetPx.floatValue
          if (current > 0f) {
            settleOrDismiss(available.y)
            return available
          }
          return Velocity.Zero
        }
      }
    }

  // Dedicated header drag modifier covering handle, search bar, and category pills
  val headerDragModifier =
    Modifier.pointerInput(isOpen) {
      val velocityTracker = VelocityTracker()
      detectVerticalDragGestures(
        onDragStart = {
          cancelPullAnim()
          velocityTracker.resetTracking()
        },
        onDragCancel = {
          settleOrDismiss(0f)
          velocityTracker.resetTracking()
        },
        onDragEnd = {
          val vy = velocityTracker.calculateVelocity().y
          velocityTracker.resetTracking()
          settleOrDismiss(vy)
        },
        onVerticalDrag = { change, dragAmount ->
          if (isDismissing) return@detectVerticalDragGestures
          velocityTracker.addPosition(change.uptimeMillis, change.position)
          val next = (pullOffsetPx.floatValue + dragAmount).coerceAtLeast(0f)
          if (next > 0f || pullOffsetPx.floatValue > 0f) {
            change.consume()
            pullOffsetPx.floatValue = next
          }
        },
      )
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .statusBarsPadding()
        .onSizeChanged { drawerHeightPx = it.height.toFloat().coerceAtLeast(1f) },
  ) {
    FluentGlassSurface(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            translationY = pullOffsetPx.floatValue.coerceAtLeast(0f)
          }
          .nestedScroll(drawerNestedScrollConnection)
          .testTag("app_drawer_sheet"),
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      elevated = true,
      alphaOverride = 0.94f,
      surfaceColorOverride = if (acrylic.isLight) Color(0xF0FFFFFF) else Color(0xF0161616),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .navigationBarsPadding()
            .then(if (isOpen) Modifier.imePadding() else Modifier),
      ) {
        // Dedicated draggable top header (handle + search bar) always pulls sheet down
        Column(modifier = Modifier.fillMaxWidth().then(headerDragModifier)) {
        // Drag handle to dismiss
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onDismiss() }
              .padding(top = 10.dp, bottom = 6.dp)
              .testTag("drawer_dismiss_handle"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.width(40.dp)
                .height(4.dp)
                .clip(FluentPillShape)
                .background(acrylic.primaryText.copy(alpha = 0.35f)),
          )
        }

        // Search Top Bar + 3-Dot Overflow Menu
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FluentGlassSurface(
            modifier = Modifier.weight(1f).height(48.dp),
            shape = FluentPillShape,
            alphaOverride = if (acrylic.isLight) 0.72f else 0.48f,
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search apps",
                tint = acrylic.accentColor,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.searchQuery.isEmpty()) {
                  Text(
                    text = "Search apps...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = acrylic.secondaryText,
                  )
                }
                BasicTextField(
                  value = state.searchQuery,
                  onValueChange = onQueryChange,
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(color = acrylic.primaryText),
                  cursorBrush = SolidColor(acrylic.accentColor),
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions =
                    KeyboardActions(
                      onSearch = {
                        val firstMatch = state.visibleApps.firstOrNull()
                        if (firstMatch != null) {
                          keyboardController?.hide()
                          onLaunchApp(firstMatch)
                        } else if (state.searchQuery.isNotBlank()) {
                          keyboardController?.hide()
                          SystemControls.launchWebSearch(context, state.searchQuery)
                        }
                      }
                    ),
                  modifier =
                    Modifier.fillMaxWidth()
                      .focusRequester(focusRequester)
                      .onFocusChanged { focusState ->
                        isSearchFocused = focusState.isFocused
                      }
                      .testTag("drawer_search_input"),
                )
              }
              if (state.searchQuery.isNotEmpty() || isSearchFocused) {
                IconButton(
                  onClick = exitSearchMode,
                  modifier = Modifier.testTag("drawer_search_clear"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search and return to apps",
                    tint = acrylic.secondaryText,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          Box {
            IconButton(
              onClick = { showOverflowMenu = true },
              modifier = Modifier.testTag("drawer_overflow_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = acrylic.primaryText,
              )
            }
            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text("Hidden Apps Vault") },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                onClick = {
                  showOverflowMenu = false
                  onOpenHiddenVault()
                },
              )
              DropdownMenuItem(
                text = {
                  val nextSort =
                    when (state.sortMode) {
                      DrawerSortMode.A_TO_Z -> DrawerSortMode.Z_TO_A
                      DrawerSortMode.Z_TO_A -> DrawerSortMode.MOST_USED
                      DrawerSortMode.MOST_USED -> DrawerSortMode.A_TO_Z
                    }
                  Text("Order: ${state.sortMode.displayName} → ${nextSort.displayName}")
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, null) },
                onClick = {
                  showOverflowMenu = false
                  val next =
                    when (state.sortMode) {
                      DrawerSortMode.A_TO_Z -> DrawerSortMode.Z_TO_A
                      DrawerSortMode.Z_TO_A -> DrawerSortMode.MOST_USED
                      DrawerSortMode.MOST_USED -> DrawerSortMode.A_TO_Z
                    }
                  onSortModeChange(next)
                },
              )
              DropdownMenuItem(
                text = { Text("Launcher Settings") },
                leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                onClick = {
                  showOverflowMenu = false
                  onOpenSettings()
                },
              )
            }
          }
        }
        }

        // Universal Instant Search: Live Quick Math Answer
        AnimatedVisibility(visible = quickMathResult != null) {
          if (quickMathResult != null) {
            FluentGlassSurface(
              shape = RoundedCornerShape(18.dp),
              alphaOverride = if (acrylic.isLight) 0.85f else 0.52f,
              modifier =
                Modifier.fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 4.dp)
                  .testTag("drawer_quick_math_card"),
              onClick = { clipboard.setText(AnnotatedString(quickMathResult)) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Rounded.Calculate,
                  contentDescription = null,
                  tint = acrylic.accentColor,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "= $quickMathResult",
                    style = MaterialTheme.typography.titleLarge,
                    color = acrylic.primaryText,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Tap to copy result",
                    style = MaterialTheme.typography.labelSmall,
                    color = acrylic.secondaryText,
                  )
                }
                Icon(
                  Icons.Rounded.ContentCopy,
                  contentDescription = "Copy math answer",
                  tint = acrylic.secondaryText,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        // Universal Instant Search: Matching Contacts with One-Tap Dial
        AnimatedVisibility(visible = state.searchQuery.trim().length >= 2) {
          Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            if (state.contactMatches.isNotEmpty()) {
              state.contactMatches.forEach { contact ->
                FluentGlassSurface(
                  shape = RoundedCornerShape(16.dp),
                  alphaOverride = if (acrylic.isLight) 0.78f else 0.42f,
                  modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                  onClick = { ContactSearchHelper.dialContact(context, contact.phoneNumber) },
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      Icons.Rounded.PersonSearch,
                      contentDescription = null,
                      tint = acrylic.accentColor,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = contact.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = acrylic.primaryText,
                        fontWeight = FontWeight.Medium,
                      )
                      Text(
                        text = contact.phoneNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = acrylic.secondaryText,
                      )
                    }
                    IconButton(
                      onClick = { ContactSearchHelper.dialContact(context, contact.phoneNumber) },
                    ) {
                      Icon(
                        Icons.Rounded.Call,
                        contentDescription = "Call ${contact.displayName}",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }
              }
            } else if (!state.hasContactsPermission && quickMathResult == null) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.End,
              ) {
                Box(
                  modifier =
                    Modifier.clip(FluentPillShape)
                      .background(acrylic.accentColor.copy(alpha = 0.16f))
                      .clickable {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                      }
                      .padding(horizontal = 12.dp, vertical = 6.dp)
                      .testTag("drawer_enable_contacts_chip"),
                ) {
                  Text(
                    text = "Search contacts",
                    style = MaterialTheme.typography.labelMedium,
                    color = acrylic.accentColor,
                  )
                }
              }
            }
          }
        }

        // Smooth crossfade between Full A–Z Drawer, Focused Recent & Suggested (4 apps), and Live Search Results
        AnimatedContent(
          targetState = contentMode,
          transitionSpec = {
            (fadeIn(animationSpec = tween(200)) +
              scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
              )) togetherWith fadeOut(animationSpec = tween(140))
          },
          label = "drawer_search_mode_transition",
          modifier = Modifier.fillMaxWidth().weight(1f),
        ) { mode ->
          when (mode) {
            DrawerContentMode.FOCUSED_SUGGESTIONS -> {
              Column(
                modifier =
                  Modifier.fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("drawer_focused_suggestions"),
              ) {
                Text(
                  text = "Recent & Suggested",
                  style = MaterialTheme.typography.labelLarge,
                  color = acrylic.secondaryText,
                  modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                )
                FluentGlassSurface(
                  shape = RoundedCornerShape(22.dp),
                  alphaOverride = if (acrylic.isLight) 0.72f else 0.42f,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                  ) {
                    topSuggestedApps.forEach { app ->
                      val suggestedKey = "suggested_${app.uniqueKey}"
                      Box(
                        modifier =
                          Modifier.weight(1f)
                            .onPlaced { coords ->
                              itemCoordsMap[suggestedKey] = coords
                            },
                        contentAlignment = Alignment.Center,
                      ) {
                        AppIconView(
                          label = app.label,
                          packageName = app.packageName,
                          iconBitmap = app.icon,
                          edgeColorArgb = app.edgeColorArgb,
                          isLegacyIcon = app.isLegacyIcon,
                          iconShape = prefs.iconShape,
                          iconSize = prefs.iconSizeDp.coerceIn(46, 56).dp,
                          showLabel = true,
                          labelColor = acrylic.primaryText,
                          testTag = "drawer_suggested_${app.packageName}",
                          onClick = {
                            keyboardController?.hide()
                            onLaunchApp(app)
                          },
                          onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeContextAnchor = itemCoordsMap[suggestedKey]?.takeIf { it.isAttached }?.boundsInRoot()
                            activeContextApp = app
                          },
                        )
                      }
                    }
                    repeat((4 - topSuggestedApps.size).coerceAtLeast(0)) {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
              }
            }

            DrawerContentMode.SEARCH_RESULTS -> {
              if (state.visibleApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                  Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Search,
                      contentDescription = null,
                      tint = acrylic.secondaryText.copy(alpha = 0.6f),
                      modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                      text = "No apps match \"${state.searchQuery}\"",
                      style = MaterialTheme.typography.titleMedium,
                      color = acrylic.primaryText,
                      textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                      onClick = {
                        keyboardController?.hide()
                        SystemControls.launchWebSearch(context, state.searchQuery)
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = acrylic.accentColor),
                    ) {
                      Text("Search web for \"${state.searchQuery}\"")
                    }
                  }
                }
              } else {
                val columns = prefs.drawerColumns.coerceIn(4, 5)
                LazyVerticalGrid(
                  columns = GridCells.Fixed(columns),
                  contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier.fillMaxSize().testTag("drawer_search_results_grid"),
                ) {
                  items(state.visibleApps, key = { it.uniqueKey }) { app ->
                    val searchKey = "search_${app.uniqueKey}"
                    Box(
                      modifier =
                        Modifier.animateItem(
                          fadeInSpec = tween(140),
                          fadeOutSpec = tween(100),
                          placementSpec =
                            spring(
                              dampingRatio = 0.85f,
                              stiffness = Spring.StiffnessMedium,
                            ),
                        )
                          .onPlaced { coords ->
                            itemCoordsMap[searchKey] = coords
                          },
                      contentAlignment = Alignment.Center,
                    ) {
                      AppIconView(
                        label = app.label,
                        packageName = app.packageName,
                        iconBitmap = app.icon,
                        edgeColorArgb = app.edgeColorArgb,
                        isLegacyIcon = app.isLegacyIcon,
                        iconShape = prefs.iconShape,
                        iconSize = prefs.iconSizeDp.dp,
                        showLabel = prefs.showAppLabels,
                        labelColor = acrylic.primaryText,
                        hasNotificationBadge = false,
                        highlightQuery = state.searchQuery,
                        testTag = "drawer_search_app_${app.packageName}",
                        onClick = {
                          keyboardController?.hide()
                          onLaunchApp(app)
                        },
                        onLongClick = {
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          activeContextAnchor = itemCoordsMap[searchKey]?.takeIf { it.isAttached }?.boundsInRoot()
                          activeContextApp = app
                        },
                      )
                    }
                  }
                }
              }
            }

            DrawerContentMode.FULL_DRAWER -> {
              Column(modifier = Modifier.fillMaxSize()) {
                // Category Filter Pill Bar (also always drags drawer down)
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier =
                    Modifier.fillMaxWidth()
                      .then(headerDragModifier)
                      .testTag("drawer_category_pills"),
                ) {
                  items(AppCategory.entries, key = { it.name }) { category ->
                    val selected = state.selectedCategory == category
                    val pillBg by
                      animateColorAsState(
                        targetValue =
                          if (selected) acrylic.accentColor
                          else acrylic.primaryText.copy(alpha = 0.09f),
                        animationSpec = tween(180),
                        label = "cat_pill_bg",
                      )
                    val pillTextColor by
                      animateColorAsState(
                        targetValue = if (selected) Color.White else acrylic.primaryText,
                        animationSpec = tween(180),
                        label = "cat_pill_fg",
                      )
                    val pillScale by
                      animateFloatAsState(
                        targetValue = if (selected) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        label = "cat_pill_scale",
                      )
                    Box(
                      modifier =
                        Modifier.graphicsLayer {
                          scaleX = pillScale
                          scaleY = pillScale
                        }
                          .clip(FluentPillShape)
                          .background(pillBg)
                          .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCategorySelect(category)
                          }
                          .padding(horizontal = 14.dp, vertical = 8.dp)
                          .testTag("drawer_cat_${category.name}"),
                    ) {
                      Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = pillTextColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                      )
                    }
                  }
                }

                // Recent Apps Strip (smoothly expands/collapses on category switch)
                AnimatedVisibility(
                  visible =
                    prefs.showRecentAppsRow &&
                      state.selectedCategory == AppCategory.ALL &&
                      state.recentApps.isNotEmpty(),
                  enter =
                    expandVertically(
                      animationSpec =
                        spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(180)),
                  exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                ) {
                  Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                      text = "Recent",
                      style = MaterialTheme.typography.labelLarge,
                      color = acrylic.secondaryText,
                      modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp),
                    )
                    LazyRow(
                      contentPadding = PaddingValues(horizontal = 16.dp),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    ) {
                      items(state.recentApps.take(5), key = { "recent_${it.uniqueKey}" }) { app ->
                        val recentKey = "recent_${app.uniqueKey}"
                        Box(
                          modifier =
                            Modifier.animateItem(
                              fadeInSpec = tween(140),
                              fadeOutSpec = tween(100),
                              placementSpec =
                                spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
                            )
                              .onPlaced { coords ->
                                itemCoordsMap[recentKey] = coords
                              },
                          contentAlignment = Alignment.Center,
                        ) {
                          AppIconView(
                            label = app.label,
                            packageName = app.packageName,
                            iconBitmap = app.icon,
                            edgeColorArgb = app.edgeColorArgb,
                            isLegacyIcon = app.isLegacyIcon,
                            iconShape = prefs.iconShape,
                            iconSize = (prefs.iconSizeDp - 4).coerceIn(44, 54).dp,
                            showLabel = true,
                            labelColor = acrylic.primaryText,
                            onClick = { onLaunchApp(app) },
                            onLongClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                              activeContextAnchor = itemCoordsMap[recentKey]?.takeIf { it.isAttached }?.boundsInRoot()
                              activeContextApp = app
                            },
                          )
                        }
                      }
                    }
                    HorizontalDivider(
                      color = acrylic.divider,
                      modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                  }
                }

                // Main App Grid + Right-Edge A–Z Fast-Scroller Rail
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                  if (state.visibleApps.isEmpty()) {
                    Column(
                      modifier = Modifier.align(Alignment.Center).padding(32.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = acrylic.secondaryText.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp),
                      )
                      Spacer(modifier = Modifier.height(12.dp))
                      Text(
                        text = "No apps found",
                        style = MaterialTheme.typography.titleMedium,
                        color = acrylic.primaryText,
                        textAlign = TextAlign.Center,
                      )
                    }
                  } else {
                    val columns = prefs.drawerColumns.coerceIn(4, 5)
                    LazyVerticalGrid(
                      state = gridState,
                      columns = GridCells.Fixed(columns),
                      contentPadding =
                        PaddingValues(start = 10.dp, end = 34.dp, top = 8.dp, bottom = 24.dp),
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                      modifier = Modifier.fillMaxSize().testTag("drawer_app_grid"),
                    ) {
                      items(
                        items = state.visibleApps,
                        key = { it.uniqueKey },
                        contentType = { "app_icon" },
                      ) { app ->
                        Box(
                          modifier =
                            Modifier.animateItem(
                              fadeInSpec = tween(140),
                              fadeOutSpec = tween(100),
                              placementSpec =
                                spring(
                                  dampingRatio = 0.85f,
                                  stiffness = Spring.StiffnessMedium,
                                ),
                            )
                              .onPlaced { coords ->
                                itemCoordsMap[app.uniqueKey] = coords
                              },
                          contentAlignment = Alignment.Center,
                        ) {
                          AppIconView(
                            label = app.label,
                            packageName = app.packageName,
                            iconBitmap = app.icon,
                            edgeColorArgb = app.edgeColorArgb,
                            isLegacyIcon = app.isLegacyIcon,
                            iconShape = prefs.iconShape,
                            iconSize = prefs.iconSizeDp.dp,
                            showLabel = prefs.showAppLabels,
                            labelColor = acrylic.primaryText,
                            hasNotificationBadge = false,
                            testTag = "drawer_app_${app.packageName}",
                            onClick = { onLaunchApp(app) },
                            onLongClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                              activeContextAnchor = itemCoordsMap[app.uniqueKey]?.takeIf { it.isAttached }?.boundsInRoot()
                              activeContextApp = app
                            },
                          )
                        }
                      }
                    }

                    // Right-Edge A–Z Alphabet Fast-Scroller Rail
                    if (state.sortMode == DrawerSortMode.A_TO_Z) {
                      Column(
                        modifier =
                          Modifier.align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(28.dp)
                            .padding(vertical = 8.dp)
                            .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                            .pointerInput(letterIndexMap) {
                              detectTapGestures { offset ->
                                val index =
                                  ((offset.y / railHeightPx) * ALPHABET.size)
                                    .toInt()
                                    .coerceIn(0, ALPHABET.lastIndex)
                                val letter = ALPHABET[index]
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                jumpToLetter(letter)
                              }
                            }
                            .pointerInput(letterIndexMap) {
                              detectVerticalDragGestures(
                                onDragEnd = { activeScrubLetter = null },
                                onDragCancel = { activeScrubLetter = null },
                                onVerticalDrag = { change, _ ->
                                  val y = change.position.y.coerceIn(0f, railHeightPx)
                                  val index =
                                    ((y / railHeightPx) * ALPHABET.size)
                                      .toInt()
                                      .coerceIn(0, ALPHABET.lastIndex)
                                  val letter = ALPHABET[index]
                                  activeScrubY = y
                                  if (activeScrubLetter != letter) {
                                    activeScrubLetter = letter
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    jumpToLetter(letter)
                                  }
                                },
                              )
                            }
                            .testTag("drawer_az_rail"),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        ALPHABET.forEach { letter ->
                          val available = letterIndexMap.containsKey(letter)
                          val isActive = activeScrubLetter == letter
                          Text(
                            text = letter,
                            fontSize = 10.sp,
                            fontWeight =
                              if (isActive || available) FontWeight.Bold else FontWeight.Normal,
                            color =
                              when {
                                isActive -> acrylic.accentColor
                                available -> acrylic.primaryText.copy(alpha = 0.85f)
                                else -> acrylic.secondaryText.copy(alpha = 0.35f)
                              },
                          )
                        }
                      }
                    }

                    // Floating 48.dp Circular Letter Preview Bubble with spring pop (0f -> 1.15f -> 1.0f)
                    if (bubbleScale.value > 0.01f || activeScrubLetter != null) {
                      Box(
                        modifier =
                          Modifier.align(Alignment.TopEnd)
                            .padding(end = 48.dp)
                            .offset {
                              val bubblePx = with(density) { 48.dp.roundToPx() }
                              IntOffset(
                                x = 0,
                                y = (activeScrubY.roundToInt() - bubblePx / 2).coerceAtLeast(0),
                              )
                            }
                            .graphicsLayer {
                              val s = bubbleScale.value.coerceAtLeast(0f)
                              scaleX = s
                              scaleY = s
                              alpha = s.coerceIn(0f, 1f)
                              translationX = bubbleOffsetX.value * density.density
                            },
                      ) {
                        Box(
                          modifier =
                            Modifier.size(48.dp)
                              .clip(CircleShape)
                              .background(acrylic.accentColor),
                          contentAlignment = Alignment.Center,
                        ) {
                          Text(
                            text = activeScrubLetter ?: "",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // Floating Fluent / Pixel App Shortcuts Popup Card
    activeContextApp?.let { targetApp ->
      AppContextPopup(
        app = targetApp,
        anchorBoundsInRoot = activeContextAnchor,
        onLaunchShortcut = { s -> onLaunchShortcut(s.packageName, s.shortcutId) },
        onPinShortcutToHome = onPinShortcutToHome,
        onRequestDefaultLauncher = onRequestDefaultLauncher,
        onPinToDock = { onPinToDock(targetApp.packageName) },
        onOpenAppInfo = { onOpenAppInfo(targetApp.packageName) },
        onHideApp = { onHideApp(targetApp.packageName) },
        onUninstallApp = { onUninstallApp(targetApp.packageName) },
        onDismiss = {
          activeContextApp = null
          activeContextAnchor = null
        },
        extraActions =
          listOf(
            PopupExtraAction(
              icon = Icons.Rounded.Home,
              label = "Pin to Home",
              testTag = "popup_pin_to_home",
              onClick = { onPinToHome(targetApp.packageName) },
            )
          ),
      )
    }
  }
}
