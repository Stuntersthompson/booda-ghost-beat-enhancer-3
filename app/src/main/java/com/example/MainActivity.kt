package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.data.model.PromptExportSource
import com.example.data.repository.HistoryImportMode
import com.example.ui.components.GlobalConnectivityBanner
import com.example.ui.components.PromptExportSheet
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioNavigationRail
import com.example.ui.components.StudioSettingsDrawerSheet
import com.example.ui.components.StudioToolsSheet
import com.example.ui.components.StudioTopBar
import com.example.ui.components.UnifiedBackupSheet
import com.example.ui.components.WorkspacesOverflowSheet
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioTab
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      BooDaBeatTheme {
        MainAppContent(viewModel)
      }
    }
  }
}

@Composable
fun MainAppContent(viewModel: MainViewModel) {
  val context = LocalContext.current
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val activeLane by viewModel.activeLane.collectAsStateWithLifecycle()
  val jobType by viewModel.jobType.collectAsStateWithLifecycle()
  val bankLoadError by viewModel.bankLoadError.collectAsStateWithLifecycle()
  val connectivityState by viewModel.connectivityState.collectAsStateWithLifecycle()

  var showLaneDialog by rememberSaveable { mutableStateOf(false) }
  var showOverflowSheet by rememberSaveable { mutableStateOf(false) }
  var showToolsSheet by rememberSaveable { mutableStateOf(false) }
  var showUnifiedBackupSheet by rememberSaveable { mutableStateOf(false) }
  var showPromptExportSheet by rememberSaveable { mutableStateOf(false) }
  var exportInitialSourceName by rememberSaveable { mutableStateOf(PromptExportSource.BUILD_BOXES.name) }
  var pendingTxtExportContent by rememberSaveable { mutableStateOf("") }
  var pendingTxtExportFilename by rememberSaveable { mutableStateOf("suno_v6_prompt.txt") }

  val exportFullBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      viewModel.exportFullStudioBackupToUri(context, uri)
    }
  }

  val importFullBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      viewModel.importFullStudioBackupFromUri(context, uri, mode = HistoryImportMode.MERGE, restoreSnapshot = true)
    }
  }

  val exportPromptTxtLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/plain")
  ) { uri ->
    if (uri != null) {
      viewModel.exportPromptTextToUri(
        context = context,
        uri = uri,
        content = pendingTxtExportContent,
        filename = pendingTxtExportFilename
      )
    }
  }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val coroutineScope = rememberCoroutineScope()

  BackHandler(enabled = drawerState.isOpen) {
    coroutineScope.launch {
      drawerState.close()
    }
  }
  BackHandler(enabled = showLaneDialog) { showLaneDialog = false }
  BackHandler(enabled = showOverflowSheet) { showOverflowSheet = false }
  BackHandler(enabled = showToolsSheet) { showToolsSheet = false }
  BackHandler(enabled = showUnifiedBackupSheet) { showUnifiedBackupSheet = false }
  BackHandler(enabled = showPromptExportSheet) { showPromptExportSheet = false }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = true,
    scrimColor = Color.Black.copy(alpha = 0.65f),
    drawerContent = {
      StudioSettingsDrawerSheet(
        viewModel = viewModel,
        onClose = {
          coroutineScope.launch { drawerState.close() }
        },
        onOpenTools = { showToolsSheet = true },
        onOpenFullBackup = { showUnifiedBackupSheet = true }
      )
    }
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = StudioBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          StudioTopBar(
            activeLane = activeLane,
            jobType = jobType,
            onJobTypeChanged = { viewModel.setJobType(it) },
            onLaneClick = { showLaneDialog = true },
            onToolsClick = { showToolsSheet = true },
            onSettingsClick = {
              coroutineScope.launch { drawerState.open() }
            },
            onExportClick = {
              exportInitialSourceName = if (currentTab == StudioTab.SIMPLE) {
                PromptExportSource.SIMPLE_COMPOSER.name
              } else {
                PromptExportSource.BUILD_BOXES.name
              }
              showPromptExportSheet = true
            }
          )
        },
        bottomBar = {
          if (!useNavRail) {
            StudioBottomBar(
              currentTab = currentTab,
              onTabSelected = { viewModel.setTab(it) },
              onOpenMoreSheet = { showOverflowSheet = true }
            )
          }
        }
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          if (useNavRail) {
            StudioNavigationRail(
              currentTab = currentTab,
              onTabSelected = { viewModel.setTab(it) }
            )
          }

          Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            GlobalConnectivityBanner(
              state = connectivityState,
              onRetry = { viewModel.retryConnectionAndLastRequest() },
              onDismiss = { viewModel.dismissConnectivityBanner() }
            )

            val loadError = bankLoadError
            if (loadError != null) {
              Surface(
                color = Color(0x22EF4444),
                modifier = Modifier
                  .fillMaxWidth()
                  .border(0.5.dp, StudioMiss.copy(alpha = 0.5f))
                  .testTag("bank_load_error_banner")
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                  ) {
                    Icon(
                      imageVector = Icons.Default.Warning,
                      contentDescription = "Prompt bank warning",
                      tint = StudioMiss,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = loadError,
                      style = MaterialTheme.typography.labelSmall,
                      color = TextPrimary
                    )
                  }
                  TextButton(
                    onClick = { viewModel.retryPromptBankLoad() },
                    modifier = Modifier
                      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                      .testTag("action_retry_bank_load")
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = AmberGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Retry", color = AmberGold, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                  }
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (currentTab) {
                StudioTab.ANALYZE -> AnalyzeScreen(viewModel)
                StudioTab.STYLES -> StyleGeneratorScreen(viewModel, onOpenFullBackup = { showUnifiedBackupSheet = true })
                StudioTab.LIBRARY -> LibraryScreen(viewModel, onOpenFullBackup = { showUnifiedBackupSheet = true })
                StudioTab.BUILD -> BuildScreen(
                  viewModel = viewModel,
                  onOpenExportSheet = {
                    exportInitialSourceName = PromptExportSource.BUILD_BOXES.name
                    showPromptExportSheet = true
                  }
                )
                StudioTab.SIMPLE -> SimpleScreen(
                  viewModel = viewModel,
                  onOpenExportSheet = {
                    exportInitialSourceName = PromptExportSource.SIMPLE_COMPOSER.name
                    showPromptExportSheet = true
                  }
                )
                StudioTab.LANES -> LanesScreen(viewModel)
                StudioTab.TAKES -> TakesScreen(viewModel, onOpenFullBackup = { showUnifiedBackupSheet = true })
                StudioTab.ADVISOR -> AdvisorScreen(viewModel)
                StudioTab.TEMPLATE_PICKER -> TemplatePickerScreen(viewModel)
                StudioTab.SESSIONS -> SavedSessionsScreen(viewModel)
              }
            }
          }
        }
      }
    }
  }

  if (showOverflowSheet) {
    WorkspacesOverflowSheet(
      currentTab = currentTab,
      onSelectTab = { viewModel.setTab(it) },
      onOpenTools = { showToolsSheet = true },
      onOpenFullBackup = { showUnifiedBackupSheet = true },
      onOpenPreferences = {
        coroutineScope.launch { drawerState.open() }
      },
      onDismiss = { showOverflowSheet = false }
    )
  }

  if (showToolsSheet) {
    StudioToolsSheet(
      viewModel = viewModel,
      onOpenFullBackup = { showUnifiedBackupSheet = true },
      onDismiss = { showToolsSheet = false }
    )
  }

  if (showUnifiedBackupSheet) {
    UnifiedBackupSheet(
      viewModel = viewModel,
      onLaunchExportFile = {
        exportFullBackupLauncher.launch("booda_studio_backup_v2.json")
      },
      onLaunchImportFile = {
        importFullBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
      },
      onDismiss = { showUnifiedBackupSheet = false }
    )
  }

  if (showPromptExportSheet) {
    val initialSource = PromptExportSource.entries.firstOrNull { it.name == exportInitialSourceName }
      ?: PromptExportSource.BUILD_BOXES
    PromptExportSheet(
      viewModel = viewModel,
      initialSource = initialSource,
      onSaveTxtFile = { suggestedFilename, formattedText ->
        pendingTxtExportFilename = suggestedFilename
        pendingTxtExportContent = formattedText
        exportPromptTxtLauncher.launch(suggestedFilename)
      },
      onDismiss = { showPromptExportSheet = false }
    )
  }

  if (showLaneDialog) {
    Dialog(onDismissRequest = { showLaneDialog = false }) {
      Surface(
        color = StudioCardElevated,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.75f)
          .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "SELECT SUBGENRE LANE",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = AmberGold
            )
            IconButton(
              onClick = { showLaneDialog = false },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
              Icon(Icons.Default.Close, contentDescription = "Close subgenre lane picker", tint = TextSecondary)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
          ) {
            items(viewModel.bankRepo.allLanes, key = { it }) { lane ->
              val isSelected = lane == activeLane
              Surface(
                color = if (isSelected) AmberContainer else StudioCard,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    viewModel.setLane(lane)
                    showLaneDialog = false
                  }
                  .border(0.5.dp, if (isSelected) AmberGold else StudioBorder, RoundedCornerShape(8.dp))
                  .semantics {
                    contentDescription = "$lane subgenre lane${if (isSelected) ", active" else ""}"
                  }
                  .testTag("dialog_lane_$lane")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = lane,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) AmberGold else TextPrimary
                  )
                  if (isSelected) {
                    Text(
                      text = "ACTIVE",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = AmberGold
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
