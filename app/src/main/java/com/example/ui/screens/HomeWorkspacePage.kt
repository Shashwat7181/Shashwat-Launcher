package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.layout.ContentScale
import com.example.data.model.AppInfo
import com.example.data.model.AppShortcutItem
import com.example.data.model.HomeClockStyle
import com.example.data.model.HomeCustomizationAction
import com.example.data.model.HomeFolder
import com.example.data.model.PinnedShortcut
import com.example.data.model.WeatherCityResult
import com.example.ui.components.AppContextPopup
import com.example.ui.components.AppIconView
import com.example.ui.components.CompactHomeWeatherWidget
import com.example.ui.components.CustomizationBarEditorDialog
import com.example.ui.components.ExpandableDock
import com.example.ui.components.FluentGlassSurface
import com.example.ui.components.FluentPillShape
import com.example.ui.components.HomeClockWidget
import com.example.ui.components.HomeFolderDialog
import com.example.ui.components.HomeFolderIcon
import com.example.ui.components.PopupExtraAction
import com.example.ui.components.WeatherCityPickerDialog
import com.example.ui.components.fluentIcon
import com.example.ui.theme.FluentTextShadow
import com.example.ui.theme.FluentTheme
import com.example.ui.theme.HomeDateTextStyle
import com.example.ui.viewmodel.LauncherUiState
import com.example.util.SystemControls
import android.widget.FrameLayout
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.HomeWidgetRecord
import com.example.data.model.WidgetSizePreset
import com.example.util.LauncherWidgetHost
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import com.example.util.AppLaunchAnimator
import com.example.util.rememberSystemMinuteMillis
import kotlin.math.hypot
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Center Home Screen (Page 1) replicating Microsoft Launcher's glance header,
 * configurable pinned grid, bottom Fluent search pill, expandable dock, and
 * empty-space gestures (swipe up drawer, swipe down notifications, double-tap lock,
 * long-press customization bar).
 */
@Composable
fun HomeWorkspacePage(
  state: LauncherUiState,
  widgetHost: LauncherWidgetHost,
  currentPage: Int,
  onSwipeUpOpenDrawer: () -> Unit,
  onSwipeDownNotifications: () -> Unit,
  onDoubleTapEmptySpace: () -> Unit,
  onOpenSearch: () -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onLaunchShortcut: (String, String) -> Unit,
  onPinShortcutToHome: (AppShortcutItem) -> Unit,
  onUnpinShortcut: (String) -> Unit,
  onPinToDock: (String) -> Unit,
  onHideApp: (String) -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onUnpinFromHome: (String) -> Unit,
  onSwapPinnedApps: (String, String) -> Unit,
  onCreateFolder: (String, String) -> Unit,
  onAddAppToFolder: (String, String) -> Unit,
  onRenameFolder: (String, String) -> Unit,
  onRemoveAppFromFolder: (String, String) -> Unit,
  onDissolveFolder: (String) -> Unit,
  onSetSwipeUpShortcut: (String, String?) -> Unit,
  onTriggerSwipeUpShortcut: (String) -> Boolean,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onUpdateGreeting: (String) -> Unit,
  onSetCustomizationBarVisible: (Boolean) -> Unit,
  onOpenWallpaperPicker: () -> Unit,
  onOpenThemes: () -> Unit,
  onOpenWidgets: () -> Unit,
  onResizeWidget: (Int, WidgetSizePreset) -> Unit,
  onRemoveWidget: (Int) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onOpenSettings: () -> Unit,
  onFetchBingWallpaper: () -> Unit,
  onEnterSleepMode: () -> Unit,
  onOpenHomeLayoutSettings: () -> Unit,
  onOpenDockSettings: () -> Unit,
  onOpenGesturesSettings: () -> Unit,
  onMoveCustomizationSlot: (Int, Int) -> Unit,
  onReplaceCustomizationSlot: (Int, HomeCustomizationAction) -> Unit,
  onResetCustomizationSlots: () -> Unit,
  onToggleTorch: () -> Unit,
  onToggleAutoRotate: () -> Unit,
  onBrightnessChange: (Int) -> Unit,
  onRequestWriteSettings: () -> Unit,
  onRefreshWeather: () -> Unit,
  onSearchWeatherCity: (String) -> Unit,
  onSelectWeatherCity: (WeatherCityResult) -> Unit,
  onApplyWeatherCityName: (String) -> Unit,
  onRemoveWeather: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val acrylic = FluentTheme.acrylic
  val prefs = state.preferences

  val nowMillis = rememberSystemMinuteMillis()

  val dateText = remember(nowMillis) { SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(nowMillis)) }
  val defaultGreeting =
    remember(nowMillis) {
      val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
      when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Quiet hours"
      }
    }
  val displayGreeting = state.customGreeting.ifBlank { defaultGreeting }

  var isDockExpanded by remember { mutableStateOf(false) }
  var showGreetingDialog by remember { mutableStateOf(false) }
  var greetingDraft by remember { mutableStateOf("") }
  var selectedHomeAppPkg by remember { mutableStateOf<String?>(null) }
  var contextPopupAnchor by remember { mutableStateOf<Rect?>(null) }
  var selectedShortcutId by remember { mutableStateOf<String?>(null) }
  var activeFolder by remember { mutableStateOf<HomeFolder?>(null) }
  var activeFolderOrigin by remember { mutableStateOf<Offset?>(null) }
  var rootCenterInRoot by remember { mutableStateOf<Offset?>(null) }
  var shortcutTargetSourcePkg by remember { mutableStateOf<String?>(null) }
  var folderMergeSourcePkg by remember { mutableStateOf<String?>(null) }
  var selectedWidgetId by remember { mutableStateOf<Int?>(null) }
  var showWeatherCityPicker by remember { mutableStateOf(false) }
  var showBarEditor by remember { mutableStateOf(false) }
  var barEditorInitialSlot by remember { mutableStateOf<Int?>(null) }
  var verticalDragSum by remember { mutableFloatStateOf(0f) }

  // Unified long-press / drag-to-folder GPU-only state (zero parent recomposition per move pixel)
  val gestureScope = rememberCoroutineScope()
  val slotBounds = remember { mutableMapOf<String, Rect>() }
  var homeBoxTopLeftInRoot by remember { mutableStateOf(Offset.Zero) }
  var dockBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
  var searchPillBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
  var widgetsColumnBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
  var activeIconPointerDown by remember { mutableStateOf(false) }
  var heldPkg by remember { mutableStateOf<String?>(null) }
  var draggingPkg by remember { mutableStateOf<String?>(null) }
  var snappingBackPkg by remember { mutableStateOf<String?>(null) }
  val dragOffsetX = remember { Animatable(0f) }
  val dragOffsetY = remember { Animatable(0f) }
  var hoverTargetKey by remember { mutableStateOf<String?>(null) }

  val appMap = remember(state.allApps) { state.allApps.associateBy { it.packageName } }
  val orderedPinnedApps =
    remember(prefs.pinnedHomeApps, appMap, prefs.hiddenApps) {
      prefs.pinnedHomeApps
        .sortedWith(compareBy({ it.page }, { it.row }, { it.column }))
        .mapNotNull { pin -> appMap[pin.packageName]?.takeIf { it.packageName !in prefs.hiddenApps } }
    }
  val homeFolders =
    remember(prefs.homeFolders, appMap, prefs.hiddenApps) {
      prefs.homeFolders.filter { folder ->
        folder.appPackages.any { pkg -> pkg !in prefs.hiddenApps && appMap.containsKey(pkg) }
      }
    }

  val currentDockExpanded by rememberUpdatedState(isDockExpanded)
  val currentCustomizationBarVisible by rememberUpdatedState(state.isCustomizationBarVisible)
  val currentSelectedWidgetId by rememberUpdatedState(selectedWidgetId)
  val currentIconPointerDown by rememberUpdatedState(activeIconPointerDown)
  val currentHeldPkg by rememberUpdatedState(heldPkg)
  val currentDraggingPkg by rememberUpdatedState(draggingPkg)
  val currentSelectedHomeAppPkg by rememberUpdatedState(selectedHomeAppPkg)
  val currentSelectedShortcutId by rememberUpdatedState(selectedShortcutId)
  val currentActiveFolder by rememberUpdatedState(activeFolder)
  val currentHomeTopLeft by rememberUpdatedState(homeBoxTopLeftInRoot)
  val currentDockBounds by rememberUpdatedState(dockBoundsInRoot)
  val currentSearchPillBounds by rememberUpdatedState(searchPillBoundsInRoot)
  val currentWidgetsBounds by rememberUpdatedState(widgetsColumnBoundsInRoot)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .onGloballyPositioned { coords ->
          val rootRect = coords.boundsInRoot()
          homeBoxTopLeftInRoot = rootRect.topLeft
          rootCenterInRoot = rootRect.center
        }
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = {
              if (currentDockExpanded) isDockExpanded = false
              if (currentCustomizationBarVisible) onSetCustomizationBarVisible(false)
              if (currentSelectedWidgetId != null) selectedWidgetId = null
            },
            onDoubleTap = { onDoubleTapEmptySpace() },
            onLongPress = { localOffset ->
              val rootTap = currentHomeTopLeft + localOffset
              val overInteractiveItem =
                slotBounds.values.any { it.contains(rootTap) } ||
                  (currentDockBounds?.contains(rootTap) == true) ||
                  (currentSearchPillBounds?.contains(rootTap) == true) ||
                  (currentWidgetsBounds?.contains(rootTap) == true)
              val busyWithItem =
                currentIconPointerDown ||
                  currentHeldPkg != null ||
                  currentDraggingPkg != null ||
                  currentSelectedHomeAppPkg != null ||
                  currentSelectedShortcutId != null ||
                  currentActiveFolder != null ||
                  currentSelectedWidgetId != null
              if (!overInteractiveItem && !busyWithItem) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSetCustomizationBarVisible(true)
              }
            },
          )
        }
        .pointerInput(Unit) {
          detectVerticalDragGestures(
            onDragStart = { verticalDragSum = 0f },
            onDragEnd = {
              if (verticalDragSum < -80f) {
                onSwipeUpOpenDrawer()
              } else if (verticalDragSum > 80f) {
                onSwipeDownNotifications()
              }
              verticalDragSum = 0f
            },
            onVerticalDrag = { _, dragAmount -> verticalDragSum += dragAmount },
          )
        },
  ) {
    Column(
      modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
      // Top Glance Header
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          HomeClockWidget(
            clockStyle = prefs.homeClockStyle,
            nowMillis = nowMillis,
            dateText = dateText,
            onClick = { SystemControls.openClockApp(context) },
          )
        }

        Spacer(modifier = Modifier.height(2.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
              .clickable {
                greetingDraft = state.customGreeting
                showGreetingDialog = true
              }
              .padding(vertical = 2.dp)
              .testTag("home_greeting_row"),
        ) {
          if (prefs.homeClockStyle != HomeClockStyle.MINIMAL_ANALOG_DIGITAL) {
            Text(
              text = dateText,
              style = HomeDateTextStyle,
              color = Color.White.copy(alpha = 0.94f),
            )
            Text(
              text = "  •  $displayGreeting",
              style = HomeDateTextStyle.copy(fontWeight = FontWeight.Normal),
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Text(
              text = displayGreeting,
              style = HomeDateTextStyle.copy(fontWeight = FontWeight.Normal),
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Active Android Widgets (below the clock) + Pinned Home Grid (4x5 or 5x6)
      val columns = prefs.gridColumns.coerceIn(4, 5)
      val maxRows = prefs.gridRows.coerceIn(5, 6)
      val maxSlots = columns * maxRows
      val homeItems =
        remember(homeFolders, orderedPinnedApps, prefs.pinnedShortcuts, maxSlots) {
          buildList<Any> {
            homeFolders.forEach { add(it) }
            orderedPinnedApps.forEach { add(it) }
            prefs.pinnedShortcuts.forEach { add(it) }
          }.take(maxSlots)
        }
      val rows = homeItems.chunked(columns)

      val hasWidgets = prefs.showWeatherOnHome || prefs.homeWidgets.isNotEmpty()

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 12.dp)
            .then(
              if (hasWidgets) Modifier.verticalScroll(rememberScrollState())
              else Modifier
            ),
        verticalArrangement =
          if (hasWidgets) Arrangement.Top else Arrangement.Bottom,
      ) {
        if (hasWidgets) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .onGloballyPositioned { widgetsColumnBoundsInRoot = it.boundsInRoot() }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (prefs.showWeatherOnHome) {
              CompactHomeWeatherWidget(
                weatherState = state.weather,
                configuredCity = prefs.weatherCityName,
                glassOpacity = prefs.glassOpacity,
                onRefresh = onRefreshWeather,
                onOpenCityPicker = { showWeatherCityPicker = true },
                onRemove = onRemoveWeather,
              )
            }
            prefs.homeWidgets.forEach { widgetRecord ->
              HomeAppWidgetCard(
                record = widgetRecord,
                widgetHost = widgetHost,
                isToolbarVisible = selectedWidgetId == widgetRecord.appWidgetId,
                onLongPress = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  selectedWidgetId = widgetRecord.appWidgetId
                },
                onDismissToolbar = {
                  if (selectedWidgetId == widgetRecord.appWidgetId) selectedWidgetId = null
                },
                onResize = { newSize ->
                  onResizeWidget(widgetRecord.appWidgetId, newSize)
                },
                onRemove = {
                  selectedWidgetId = null
                  onRemoveWidget(widgetRecord.appWidgetId)
                },
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .then(if (!hasWidgets) Modifier.weight(1f) else Modifier),
          contentAlignment = Alignment.BottomCenter,
        ) {
          if (homeItems.isEmpty() && !hasWidgets) {
          Column(
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "Swipe up to open your apps",
              color = Color.White.copy(alpha = 0.86f),
              style = MaterialTheme.typography.bodyLarge.copy(shadow = FluentTextShadow),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Long-press an app to pin it here",
              color = Color.White.copy(alpha = 0.68f),
              style = MaterialTheme.typography.bodyMedium.copy(shadow = FluentTextShadow),
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            rows.forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
              ) {
                rowItems.forEach { item ->
                  when (item) {
                    is HomeFolder -> {
                      val folderApps =
                        item.appPackages.mapNotNull { pkg ->
                          appMap[pkg]?.takeIf { it.packageName !in prefs.hiddenApps }
                        }
                      val hasBadge = false
                      val isHover = hoverTargetKey == "folder:${item.id}"
                      Box(
                        modifier =
                          Modifier.weight(1f)
                            .onGloballyPositioned { coords ->
                              slotBounds["folder:${item.id}"] = coords.boundsInRoot()
                            }
                            .then(
                              if (isHover) {
                                Modifier.clip(RoundedCornerShape(18.dp))
                                  .background(Color.White.copy(alpha = 0.20f))
                              } else {
                                Modifier
                              }
                            ),
                        contentAlignment = Alignment.Center,
                      ) {
                        HomeFolderIcon(
                          folder = item,
                          apps = folderApps,
                          iconSize = prefs.iconSizeDp.dp,
                          showLabel = prefs.showAppLabels,
                          hasNotificationBadge = hasBadge,
                          onClick = {
                            activeFolderOrigin = slotBounds["folder:${item.id}"]?.center
                            activeFolder = item
                          },
                        )
                      }
                    }

                    is AppInfo -> {
                      val app = item
                      val hasShortcut = prefs.swipeUpShortcuts.containsKey(app.packageName)
                      val isHeldThis = heldPkg == app.packageName
                      val isDraggingThis = draggingPkg == app.packageName
                      val isSnappingThis = snappingBackPkg == app.packageName
                      val isElevatedThis = isHeldThis || isDraggingThis || isSnappingThis
                      val isHover = hoverTargetKey == app.packageName
                      var isPressedThis by remember(app.packageName) { mutableStateOf(false) }

                      val liftScale by
                        animateFloatAsState(
                          targetValue =
                            when {
                              isDraggingThis -> 1.10f
                              isHeldThis -> 1.06f
                              else -> 1f
                            },
                          animationSpec =
                            spring(
                              dampingRatio = 0.72f,
                              stiffness = Spring.StiffnessMedium,
                            ),
                          label = "home_icon_lift_scale",
                        )

                      Box(
                        modifier =
                          Modifier.weight(1f)
                            .zIndex(if (isElevatedThis) 10f else 0f)
                            .onGloballyPositioned { coords ->
                              slotBounds[app.packageName] = coords.boundsInRoot()
                            }
                            .then(
                              if (isHover) {
                                Modifier.clip(RoundedCornerShape(18.dp))
                                  .background(Color.White.copy(alpha = 0.22f))
                              } else {
                                Modifier
                              }
                            )
                            .pointerInput(app.packageName, hasShortcut) {
                              val longPressTimeoutMs = viewConfiguration.longPressTimeoutMillis.coerceIn(380L, 500L)
                              val touchSlop = viewConfiguration.touchSlop

                              awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                val pointerId = down.id
                                activeIconPointerDown = true
                                isPressedThis = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                                try {
                                  var releasedEarly = false
                                  var movedEarly = false
                                  var latestPos = downPos

                                  // Phase 1: wait up to ~400ms for hold without crossing touch slop
                                  while (true) {
                                    val elapsed = System.currentTimeMillis() - downTime
                                    val remaining = longPressTimeoutMs - elapsed
                                    if (remaining <= 0L) break

                                    val event =
                                      withTimeoutOrNull(remaining) {
                                        awaitPointerEvent()
                                      } ?: break

                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    latestPos = change.position
                                    if (!change.pressed) {
                                      change.consume()
                                      releasedEarly = true
                                      break
                                    }
                                    if (change.isConsumed) {
                                      movedEarly = true
                                      break
                                    }
                                    val dx = latestPos.x - downPos.x
                                    val dy = latestPos.y - downPos.y
                                    if (hypot(dx, dy) > touchSlop) {
                                      movedEarly = true
                                      break
                                    }
                                  }

                                  if (releasedEarly) {
                                    isPressedThis = false
                                    // Crisp tap -> launch app with shared-element zoom from icon bounds
                                    AppLaunchAnimator.captureSourceBounds(slotBounds[app.packageName])
                                    onLaunchApp(app)
                                    return@awaitEachGesture
                                  }

                                  if (movedEarly) {
                                    isPressedThis = false
                                    // Check quick swipe-up shortcut; otherwise let pager/drawer win
                                    if (hasShortcut) {
                                      var endY = latestPos.y
                                      while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        endY = change.position.y
                                        if (!change.pressed) break
                                      }
                                      if (endY - downPos.y < -36f) {
                                        onTriggerSwipeUpShortcut(app.packageName)
                                      }
                                    }
                                    return@awaitEachGesture
                                  }

                                  // Phase 2: ~0.4s hold achieved! Gently lift icon with haptic tick.
                                  isPressedThis = false
                                  heldPkg = app.packageName
                                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                                  var startedDragging = false
                                  val holdAnchorPos = latestPos
                                  var dragTotal = Offset.Zero

                                  while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    val curPos = change.position

                                    if (!change.pressed) {
                                      change.consume()
                                      break
                                    }

                                    if (!startedDragging) {
                                      val delta = curPos - holdAnchorPos
                                      if (hypot(delta.x, delta.y) > touchSlop) {
                                        startedDragging = true
                                        draggingPkg = app.packageName
                                        snappingBackPkg = null
                                        hoverTargetKey = null
                                        dragTotal = delta
                                        gestureScope.launch {
                                          dragOffsetX.snapTo(dragTotal.x)
                                          dragOffsetY.snapTo(dragTotal.y)
                                        }
                                        change.consume()
                                      }
                                    } else {
                                      val stepDelta = curPos - change.previousPosition
                                      dragTotal += stepDelta
                                      change.consume()
                                      gestureScope.launch {
                                        dragOffsetX.snapTo(dragTotal.x)
                                        dragOffsetY.snapTo(dragTotal.y)
                                      }
                                      val origin = slotBounds[app.packageName]?.center ?: Offset.Zero
                                      val pointerPos = origin + dragTotal
                                      val newTarget =
                                        slotBounds.entries
                                          .firstOrNull { (k, rect) ->
                                            k != app.packageName && rect.contains(pointerPos)
                                          }
                                          ?.key
                                      if (newTarget != hoverTargetKey) {
                                        if (newTarget != null) {
                                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        hoverTargetKey = newTarget
                                      }
                                    }
                                  }

                                  // Phase 3: Released after hold
                                  heldPkg = null
                                  if (!startedDragging) {
                                    // Released in place -> open App Shortcuts & Context Popup
                                    contextPopupAnchor = slotBounds[app.packageName]
                                    selectedHomeAppPkg = app.packageName
                                  } else {
                                    val target = hoverTargetKey
                                    hoverTargetKey = null
                                    draggingPkg = null
                                    if (target != null && target != app.packageName) {
                                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                      if (target.startsWith("folder:")) {
                                        onAddAppToFolder(target.removePrefix("folder:"), app.packageName)
                                      } else {
                                        onCreateFolder(app.packageName, target)
                                      }
                                      gestureScope.launch {
                                        dragOffsetX.snapTo(0f)
                                        dragOffsetY.snapTo(0f)
                                      }
                                    } else {
                                      // Smooth spring snap-back on empty space or cancelled drop
                                      snappingBackPkg = app.packageName
                                      gestureScope.launch {
                                        val snapSpec =
                                          spring<Float>(
                                            dampingRatio = 0.78f,
                                            stiffness = Spring.StiffnessMediumLow,
                                          )
                                        val jobX = launch { dragOffsetX.animateTo(0f, snapSpec) }
                                        val jobY = launch { dragOffsetY.animateTo(0f, snapSpec) }
                                        jobX.join()
                                        jobY.join()
                                        if (snappingBackPkg == app.packageName) {
                                          snappingBackPkg = null
                                        }
                                      }
                                    }
                                  }
                                } finally {
                                  isPressedThis = false
                                  activeIconPointerDown = false
                                }
                              }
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
                          showElevationShadow = true,
                          showLabel = prefs.showAppLabels,
                          labelColor = Color.White,
                          hasNotificationBadge = false,
                          hasSwipeShortcut = hasShortcut,
                          enableBuiltInClick = false,
                          isExternallyPressed = isPressedThis,
                          testTag = "home_app_${app.packageName}",
                          modifier =
                            Modifier.graphicsLayer {
                              val activeOffset = isDraggingThis || isSnappingThis
                              translationX = if (activeOffset) dragOffsetX.value else 0f
                              translationY = if (activeOffset) dragOffsetY.value else 0f
                              scaleX = liftScale
                              scaleY = liftScale
                            },
                        )
                      }
                    }

                    is PinnedShortcut -> {
                      val shortcut = item
                      val parentApp = appMap[shortcut.packageName]
                      val resolvedShortcutIcon = state.pinnedShortcutIcons[shortcut.id] ?: parentApp?.icon
                      Box(
                        modifier =
                          Modifier.weight(1f).onGloballyPositioned { coords ->
                            slotBounds["shortcut:${shortcut.id}"] = coords.boundsInRoot()
                          },
                        contentAlignment = Alignment.Center,
                      ) {
                        Box {
                          AppIconView(
                            label = shortcut.label,
                            packageName = shortcut.packageName,
                            iconBitmap = resolvedShortcutIcon,
                            iconShape = prefs.iconShape,
                            iconSize = prefs.iconSizeDp.dp,
                            showElevationShadow = true,
                            showLabel = prefs.showAppLabels,
                            labelColor = Color.White,
                            testTag = "home_shortcut_${shortcut.shortcutId}",
                            onClick = { onLaunchShortcut(shortcut.packageName, shortcut.shortcutId) },
                            onLongClick = {
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                              selectedShortcutId = shortcut.id
                            },
                          )
                          // Mini parent-app badge echoing Pixel Launcher pinned shortcuts
                          if (parentApp?.icon != null && state.pinnedShortcutIcons[shortcut.id] != null) {
                            Image(
                              bitmap = parentApp.icon,
                              contentDescription = null,
                              contentScale = ContentScale.Crop,
                              modifier =
                                Modifier.align(Alignment.TopEnd)
                                  .padding(top = (prefs.iconSizeDp - 14).dp, end = 6.dp)
                                  .size(18.dp)
                                  .clip(CircleShape)
                                  .background(Color.White)
                                  .border(1.dp, Color.White, CircleShape),
                            )
                          }
                          DropdownMenu(
                            expanded = selectedShortcutId == shortcut.id,
                            onDismissRequest = { selectedShortcutId = null },
                          ) {
                            DropdownMenuItem(
                              text = { Text("Remove Shortcut") },
                              leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                              onClick = {
                                onUnpinShortcut(shortcut.id)
                                selectedShortcutId = null
                              },
                            )
                            DropdownMenuItem(
                              text = { Text("App Info") },
                              leadingIcon = { Icon(Icons.Rounded.Info, null) },
                              onClick = {
                                onOpenAppInfo(shortcut.packageName)
                                selectedShortcutId = null
                              },
                            )
                          }
                        }
                      }
                    }
                  }
                }
                repeat((columns - rowItems.size).coerceAtLeast(0)) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
      }

      // Subtle 2-page indicator dots above the search pill
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(2) { pageIdx ->
          val active = currentPage == pageIdx
          Box(
            modifier =
              Modifier.padding(horizontal = 4.dp)
                .size(if (active) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(
                  if (active) Color.White else Color.White.copy(alpha = 0.40f)
                ),
          )
        }
      }

      // Bottom Frosted Fluent Search Pill (48.dp)
      FluentGlassSurface(
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { searchPillBoundsInRoot = it.boundsInRoot() }
            .padding(horizontal = 16.dp)
            .height(48.dp)
            .testTag("home_search_pill"),
        shape = FluentPillShape,
        alphaOverride = prefs.glassOpacity.coerceIn(0.30f, 0.92f),
        onClick = onOpenSearch,
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search",
            tint = acrylic.accentColor,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Search web or apps...",
            style = MaterialTheme.typography.bodyLarge,
            color = acrylic.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = { SystemControls.launchVoiceSearch(context) },
            modifier = Modifier.testTag("home_voice_search_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Mic,
              contentDescription = "Voice search",
              tint = acrylic.primaryText,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = { SystemControls.launchCameraShortcut(context) },
            modifier = Modifier.testTag("home_lens_shortcut_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "QR and visual search",
              tint = acrylic.primaryText,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Signature Expandable Dock
      Box(
        modifier =
          Modifier.fillMaxWidth().onGloballyPositioned { dockBoundsInRoot = it.boundsInRoot() },
      ) {
        ExpandableDock(
        primaryApps = state.primaryDockApps,
        secondaryApps = state.secondaryDockApps,
        isExpanded = prefs.enableExpandableDock && isDockExpanded,
        expandableEnabled = prefs.enableExpandableDock,
        onExpandedChange = { isDockExpanded = it },
        iconShape = prefs.iconShape,
        iconSize = prefs.iconSizeDp.dp,
        glassOpacity = prefs.glassOpacity,
        isTorchOn = state.isTorchOn,
        isAutoRotateOn = state.isAutoRotateOn,
        brightnessLevel = state.brightnessLevel,
        hasWriteSettingsPermission = state.hasWriteSettingsPermission,
        unreadCounts = emptyMap(),
        swipeUpShortcuts = prefs.swipeUpShortcuts,
        onSwipeUpShortcut = onTriggerSwipeUpShortcut,
        onAppClick = onLaunchApp,
        onAppLongClick = { app ->
          contextPopupAnchor = null
          selectedHomeAppPkg = app.packageName
        },
        onAppLongClickWithBounds = { app, bounds ->
          contextPopupAnchor = bounds
          selectedHomeAppPkg = app.packageName
        },
        onWifiClick = { SystemControls.openWifiSettings(context) },
        onBluetoothClick = { SystemControls.openBluetoothSettings(context) },
        onTorchClick = onToggleTorch,
        onAutoRotateClick = onToggleAutoRotate,
        onBrightnessChange = onBrightnessChange,
        onRequestWriteSettings = onRequestWriteSettings,
        )
      }
    }

    // Transparent full-screen tap catcher so tapping anywhere outside dismisses the bar immediately
    if (state.isCustomizationBarVisible) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .zIndex(9f)
            .pointerInput(Unit) {
              detectTapGestures(
                onTap = { onSetCustomizationBarVisible(false) },
              )
            },
      )
    }

    // Long-Press Bottom Customization Bar
    val executeCustomizationAction: (HomeCustomizationAction) -> Unit = { action ->
      onSetCustomizationBarVisible(false)
      when (action) {
        HomeCustomizationAction.WALLPAPER -> onOpenWallpaperPicker()
        HomeCustomizationAction.THEMES -> onOpenThemes()
        HomeCustomizationAction.WIDGETS -> onOpenWidgets()
        HomeCustomizationAction.HIDDEN -> onOpenHiddenVault()
        HomeCustomizationAction.SETTINGS -> onOpenSettings()
        HomeCustomizationAction.BING_WALLPAPER -> onFetchBingWallpaper()
        HomeCustomizationAction.APP_DRAWER -> onSwipeUpOpenDrawer()
        HomeCustomizationAction.SEARCH -> onOpenSearch()
        HomeCustomizationAction.SLEEP_AOD -> onEnterSleepMode()
        HomeCustomizationAction.TORCH -> onToggleTorch()
        HomeCustomizationAction.HOME_LAYOUT -> onOpenHomeLayoutSettings()
        HomeCustomizationAction.DOCK_SETTINGS -> onOpenDockSettings()
        HomeCustomizationAction.GESTURES -> onOpenGesturesSettings()
      }
    }

    AnimatedVisibility(
      visible = state.isCustomizationBarVisible,
      enter = slideInVertically { it } + fadeIn(),
      exit = slideOutVertically { it } + fadeOut(),
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .zIndex(10f)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
      FluentGlassSurface(
        modifier =
          Modifier.fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("home_customization_bar"),
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        alphaOverride = 0.92f,
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp, start = 4.dp, end = 4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Quick Customize • Hold button to swap",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = acrylic.secondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Row(
              modifier =
                Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(FluentPillShape)
                  .clickable {
                    barEditorInitialSlot = null
                    showBarEditor = true
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("customize_bar_edit_button"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Reorder or replace quick buttons",
                tint = acrylic.accentColor,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Reorder / Replace",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = acrylic.accentColor,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            prefs.customizationBarActions.take(HomeCustomizationAction.SLOT_COUNT).forEachIndexed { index, action ->
              CustomizationAction(
                icon = action.fluentIcon(),
                label = action.label,
                testTag = "customize_${action.name.lowercase()}",
                modifier = Modifier.weight(1f),
                onClick = { executeCustomizationAction(action) },
                onLongClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  barEditorInitialSlot = index
                  showBarEditor = true
                },
              )
            }
          }
        }
      }
    }

    if (showBarEditor) {
      CustomizationBarEditorDialog(
        actions = prefs.customizationBarActions,
        initialPickingSlot = barEditorInitialSlot,
        onMoveSlot = onMoveCustomizationSlot,
        onReplaceSlot = onReplaceCustomizationSlot,
        onResetDefault = onResetCustomizationSlots,
        onDismiss = {
          showBarEditor = false
          barEditorInitialSlot = null
        },
      )
    }

    // In-place Smart Folder Overlay (expands from tapped folder icon with spring scaling)
    activeFolder?.let { folder ->
      val liveFolder = homeFolders.firstOrNull { it.id == folder.id }
      if (liveFolder != null) {
        val innerApps =
          liveFolder.appPackages.mapNotNull { pkg ->
            appMap[pkg]?.takeIf { it.packageName !in prefs.hiddenApps }
          }
        HomeFolderDialog(
          folder = liveFolder,
          apps = innerApps,
          iconShape = prefs.iconShape,
          unreadCounts = emptyMap(),
          onRename = { newTitle -> onRenameFolder(liveFolder.id, newTitle) },
          onLaunchApp = onLaunchApp,
          onRemoveApp = { pkg -> onRemoveAppFromFolder(liveFolder.id, pkg) },
          onDissolve = { onDissolveFolder(liveFolder.id) },
          onDismiss = {
            activeFolder = null
            activeFolderOrigin = null
          },
          originCenterInRoot = activeFolderOrigin ?: slotBounds["folder:${liveFolder.id}"]?.center,
          containerCenterInRoot = rootCenterInRoot,
        )
      } else {
        LaunchedEffect(folder.id) {
          activeFolder = null
          activeFolderOrigin = null
        }
      }
    }

    // Floating Fluent / Pixel App Shortcuts Popup Card
    selectedHomeAppPkg?.let { pkg ->
      val targetApp = appMap[pkg]
      if (targetApp != null) {
        val globalIndex = orderedPinnedApps.indexOfFirst { it.packageName == pkg }
        val extras =
          buildList {
            if (globalIndex > 0) {
              add(
                PopupExtraAction(
                  icon = Icons.AutoMirrored.Rounded.ArrowBack,
                  label = "Move Left",
                  testTag = "popup_move_left",
                  onClick = { onSwapPinnedApps(pkg, orderedPinnedApps[globalIndex - 1].packageName) },
                )
              )
            }
            if (globalIndex in 0 until orderedPinnedApps.lastIndex) {
              add(
                PopupExtraAction(
                  icon = Icons.AutoMirrored.Rounded.ArrowForward,
                  label = "Move Right",
                  testTag = "popup_move_right",
                  onClick = { onSwapPinnedApps(pkg, orderedPinnedApps[globalIndex + 1].packageName) },
                )
              )
            }
            add(
              PopupExtraAction(
                icon = Icons.Rounded.KeyboardArrowUp,
                label = "Swipe-Up Shortcut",
                testTag = "popup_swipe_shortcut",
                onClick = { shortcutTargetSourcePkg = pkg },
              )
            )
            if (globalIndex >= 0 && orderedPinnedApps.size >= 2) {
              add(
                PopupExtraAction(
                  icon = Icons.Rounded.CreateNewFolder,
                  label = "Create Folder",
                  testTag = "popup_create_folder",
                  onClick = { folderMergeSourcePkg = pkg },
                )
              )
            }
            if (globalIndex >= 0) {
              add(
                PopupExtraAction(
                  icon = Icons.Rounded.RemoveCircleOutline,
                  label = "Remove from Home",
                  testTag = "popup_unpin_home",
                  onClick = { onUnpinFromHome(pkg) },
                )
              )
            }
          }
        AppContextPopup(
          app = targetApp,
          anchorBoundsInRoot = contextPopupAnchor,
          onLaunchShortcut = { s -> onLaunchShortcut(s.packageName, s.shortcutId) },
          onPinShortcutToHome = onPinShortcutToHome,
          onRequestDefaultLauncher = onRequestDefaultLauncher,
          onPinToDock = { onPinToDock(pkg) },
          onOpenAppInfo = { onOpenAppInfo(pkg) },
          onHideApp = { onHideApp(pkg) },
          onUninstallApp = { onUninstallApp(pkg) },
          onDismiss = {
            selectedHomeAppPkg = null
            contextPopupAnchor = null
          },
          extraActions = extras,
        )
      } else {
        LaunchedEffect(pkg) {
          selectedHomeAppPkg = null
          contextPopupAnchor = null
        }
      }
    }
  }

  if (showGreetingDialog) {
    AlertDialog(
      onDismissRequest = { showGreetingDialog = false },
      title = { Text("Edit Greeting") },
      text = {
        OutlinedTextField(
          value = greetingDraft,
          onValueChange = { greetingDraft = it },
          label = { Text("Custom greeting") },
          placeholder = { Text(defaultGreeting) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("greeting_input"),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onUpdateGreeting(greetingDraft)
            showGreetingDialog = false
          },
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGreetingDialog = false }) { Text("Cancel") }
      },
    )
  }

  // Swipe-Up Shortcut Picker Dialog
  shortcutTargetSourcePkg?.let { sourcePkg ->
    val sourceLabel = appMap[sourcePkg]?.label ?: "icon"
    DockAppPickerDialog(
      slotLabel = "swipe up on $sourceLabel",
      allApps = state.allApps,
      iconShape = prefs.iconShape,
      onSelectApp = { targetApp ->
        onSetSwipeUpShortcut(sourcePkg, targetApp.packageName)
        shortcutTargetSourcePkg = null
      },
      onDismiss = { shortcutTargetSourcePkg = null },
    )
  }

  // Create Folder Target Picker Dialog (accessible alternative to dragging)
  folderMergeSourcePkg?.let { sourcePkg ->
    val otherHomeApps = orderedPinnedApps.filterNot { it.packageName == sourcePkg }
    DockAppPickerDialog(
      slotLabel = "group into folder",
      allApps = otherHomeApps,
      iconShape = prefs.iconShape,
      onSelectApp = { targetApp ->
        onCreateFolder(sourcePkg, targetApp.packageName)
        folderMergeSourcePkg = null
      },
      onDismiss = { folderMergeSourcePkg = null },
    )
  }

  if (showWeatherCityPicker) {
    WeatherCityPickerDialog(
      weatherState = state.weather,
      currentCity = prefs.weatherCityName,
      onSearchCity = onSearchWeatherCity,
      onSelectCity = onSelectWeatherCity,
      onApplyCityName = onApplyWeatherCityName,
      onDismiss = { showWeatherCityPicker = false },
    )
  }
}

@Composable
private fun HomeAppWidgetCard(
  record: HomeWidgetRecord,
  widgetHost: LauncherWidgetHost,
  isToolbarVisible: Boolean,
  onLongPress: () -> Unit,
  onDismissToolbar: () -> Unit,
  onResize: (WidgetSizePreset) -> Unit,
  onRemove: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  val providerInfo =
    remember(record.appWidgetId, record.providerPackage, record.providerClass) {
      widgetHost.getProviderInfo(record.appWidgetId)
        ?: widgetHost.findProviderInfo(record.providerPackage, record.providerClass)
    }

  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val widthDp = maxWidth.value.toInt().coerceAtLeast(160)
    val heightDp = record.sizePreset.heightDp

    LaunchedEffect(record.appWidgetId, widthDp, heightDp) {
      widgetHost.updateWidgetOptions(record.appWidgetId, widthDp, heightDp)
    }

    Box(modifier = Modifier.fillMaxWidth()) {
      if (providerInfo == null) {
        FluentGlassSurface(
          shape = RoundedCornerShape(20.dp),
          alphaOverride = 0.70f,
          modifier =
            Modifier.fillMaxWidth()
              .height(88.dp)
              .testTag("home_widget_unavailable_${record.appWidgetId}"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Widget unavailable",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = acrylic.primaryText,
              )
              Text(
                text = record.providerPackage,
                style = MaterialTheme.typography.labelSmall,
                color = acrylic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            TextButton(onClick = onRemove) {
              Text("Remove", color = Color(0xFFFF6B6B))
            }
          }
        }
      } else {
        FluentGlassSurface(
          shape = RoundedCornerShape(22.dp),
          alphaOverride = 0.16f,
          modifier =
            Modifier.fillMaxWidth()
              .height(heightDp.dp)
              .testTag("home_widget_${record.appWidgetId}"),
        ) {
          AndroidView(
            modifier = Modifier.fillMaxSize().padding(2.dp),
            factory = { ctx ->
              FrameLayout(ctx).apply {
                val hostView =
                  widgetHost.createHostView(
                    context = ctx,
                    appWidgetId = record.appWidgetId,
                    providerInfo = providerInfo,
                    onLongPress = onLongPress,
                  )
                if (hostView != null) {
                  addView(
                    hostView,
                    FrameLayout.LayoutParams(
                      FrameLayout.LayoutParams.MATCH_PARENT,
                      FrameLayout.LayoutParams.MATCH_PARENT,
                    ),
                  )
                }
              }
            },
            update = { frame ->
              val child = frame.getChildAt(0)
              if (child is com.example.util.LauncherAppWidgetHostView) {
                child.onWidgetLongPress = onLongPress
              }
            },
          )
        }
      }

      // Floating Fluent Resize & Remove Toolbar on Widget Long-Press
      androidx.compose.animation.AnimatedVisibility(
        visible = isToolbarVisible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(top = 6.dp, start = 8.dp, end = 8.dp)
            .zIndex(20f),
      ) {
        FluentGlassSurface(
          shape = FluentPillShape,
          elevated = true,
          alphaOverride = 0.94f,
          modifier = Modifier.testTag("home_widget_toolbar_${record.appWidgetId}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            WidgetSizePreset.entries.forEach { preset ->
              val selected = record.sizePreset == preset
              Box(
                modifier =
                  Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(FluentPillShape)
                    .background(
                      if (selected) acrylic.accentColor.copy(alpha = 0.22f) else Color.Transparent
                    )
                    .clickable {
                      onResize(preset)
                      onDismissToolbar()
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("widget_resize_${preset.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = preset.displayName,
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                  color = if (selected) acrylic.accentColor else acrylic.primaryText,
                  maxLines = 1,
                )
              }
            }

            IconButton(
              onClick = onRemove,
              modifier = Modifier.testTag("widget_remove_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Remove widget",
                tint = Color(0xFFFF6B6B),
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomizationAction(
  icon: ImageVector,
  label: String,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  val acrylic = FluentTheme.acrylic
  Column(
    modifier =
      modifier
        .sizeIn(minWidth = 52.dp, minHeight = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .combinedClickable(
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .padding(horizontal = 2.dp, vertical = 6.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(40.dp)
          .clip(CircleShape)
          .background(acrylic.accentColor.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = acrylic.accentColor,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
      color = acrylic.primaryText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
