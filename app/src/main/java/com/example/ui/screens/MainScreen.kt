package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActivityRecordEntity
import com.example.data.SyncLogEntity
import com.example.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    
    // ViewModel reactive states
    val records by viewModel.allRecords.collectAsStateWithLifecycle()
    val pendingRecords by viewModel.pendingRecords.collectAsStateWithLifecycle()
    val logs by viewModel.syncLogs.collectAsStateWithLifecycle()
    
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    
    val isHuaweiConnected by viewModel.isHuaweiConnected.collectAsStateWithLifecycle()
    val isStravaConnected by viewModel.isStravaConnected.collectAsStateWithLifecycle()
    val athleteName by viewModel.stravaAthleteName.collectAsStateWithLifecycle()
    val isAutoSync by viewModel.isAutoSyncEnabled.collectAsStateWithLifecycle()

    val hwClientId by viewModel.huaweiClientId.collectAsStateWithLifecycle()
    val hwClientSecret by viewModel.huaweiClientSecret.collectAsStateWithLifecycle()
    val strClientId by viewModel.stravaClientId.collectAsStateWithLifecycle()
    val strClientSecret by viewModel.stravaClientSecret.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }
    var expandedLogId by remember { mutableStateOf<Int?>(null) }
    
    // Elegant theme gradients
    val primaryGradient = Brush.horizontalGradient(
        colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
    )

    // Scroll state for deep scroll
    val scrollState = rememberScrollState()

    // Host deep link intent launcher helper
    val launchOauthBrowser = { url: String ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback snackbar trigger via ViewModel
            println("Could not launch browser for OAuth: $url")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1A1C1E))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 80.dp) // Bottom padding for navigation mockup bar
        ) {
            // --- SOPHISTICATED MAIN HEADER ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SyncHealth",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-0.5).sp
                             ),
                            color = Color(0xFFE2E2E6)
                        )
                    }

                    // Round profile container bg-[#44474B], border [#8E9199]/20
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF44474B))
                            .border(1.dp, Color(0xFF8E9199).copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Configuración API/Usuario",
                            tint = Color(0xFFD0BCFF),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Health Kit ⇄ Strava Bridge",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFC4C6CF).copy(alpha = 0.8f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                // --- CONEXIONES DE SERVICIO (GRID) ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Huawei Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                            .clickable { 
                                if (isHuaweiConnected) viewModel.disconnectHuawei() 
                                else {
                                    if (hwClientSecret.isEmpty() || hwClientId == "101234567") {
                                        showSettingsDialog = true
                                    } else {
                                        val redirectUri = "healthsync://oauth/huawei"
                                        val oauthUrl = "https://oauth-login.cloud.huawei.com/oauth2/v3/authorize?" +
                                                "client_id=$hwClientId&" +
                                                "response_type=code&" +
                                                "redirect_uri=$redirectUri&" +
                                                "scope=https://www.huawei.com/auth/healthkit/activity.read"
                                        launchOauthBrowser(oauthUrl)
                                    }
                                }
                            }
                            .testTag("real_huawei_connect"),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isHuaweiConnected) Color(0xFF2F3033) else Color(0xFF2F3033).copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(1.dp, if (isHuaweiConnected) Color(0xFF44474B) else Color(0xFF44474B).copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isHuaweiConnected) Color(0xFFD0BCFF) else Color(0xFF44474B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sensors,
                                    contentDescription = null,
                                    tint = if (isHuaweiConnected) Color(0xFF381E72) else Color(0xFFE2E2E6),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "HUAWEI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = if (isHuaweiConnected) Color(0xFFD0BCFF) else Color(0xFFC4C6CF)
                                )
                                Text(
                                    text = if (isHuaweiConnected) "Connected" else "Vincular",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE2E2E6)
                                )
                            }
                            if (!isHuaweiConnected) {
                                Text(
                                    text = "Simular",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD0BCFF),
                                    modifier = Modifier
                                        .clickable { viewModel.connectMockHuawei() }
                                        .testTag("mock_huawei_connect")
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                        }
                    }

                    // Strava Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                            .clickable { 
                                if (isStravaConnected) viewModel.disconnectStrava() 
                                else {
                                    if (strClientSecret.isEmpty() || strClientId == "12345") {
                                        showSettingsDialog = true
                                    } else {
                                        val redirectUri = "healthsync://oauth/strava"
                                        val oauthUrl = "https://www.strava.com/oauth/mobile/authorize?" +
                                                "client_id=$strClientId&" +
                                                "response_type=code&" +
                                                "redirect_uri=$redirectUri&" +
                                                "scope=activity:write&" +
                                                "approval_prompt=force"
                                        launchOauthBrowser(oauthUrl)
                                    }
                                }
                            }
                            .testTag("real_strava_connect"),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isStravaConnected) Color(0xFF2F3033) else Color(0xFF381E72).copy(alpha = 0.2f)
                        ),
                        border = BorderStroke(
                            1.dp, 
                            if (isStravaConnected) Color(0xFF44474B) else Color(0xFFD0BCFF).copy(alpha = 0.3f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isStravaConnected) Color(0xFFD0BCFF) else Color(0xFF44474B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = if (isStravaConnected) Color(0xFF381E72) else Color(0xFFE2E2E6),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "STRAVA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = if (isStravaConnected) Color(0xFFD0BCFF) else Color(0xFFC4C6CF)
                                )
                                Text(
                                    text = if (isStravaConnected) (athleteName ?: "Linked") else "Link Account",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isStravaConnected) Color(0xFFE2E2E6) else Color(0xFFD0BCFF),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isStravaConnected) {
                                Text(
                                    text = "Simular",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD0BCFF),
                                    modifier = Modifier
                                        .clickable { viewModel.connectMockStrava() }
                                        .testTag("mock_strava_connect")
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.height(1.dp))
                            }
                        }
                    }
                }

                // --- BACKGROUND WORKMANAGER AUTOMATIC SYNC CARD ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2F3033).copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, Color(0xFF44474B).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1D1B20)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AllInclusive,
                                    contentDescription = "AutoSync",
                                    tint = Color(0xFFD0BCFF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Sincronización de Fondo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE2E2E6)
                                )
                                Text(
                                    text = "Usa WorkManager para auto-subir",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFC4C6CF).copy(alpha = 0.7f)
                                )
                            }
                        }
                        
                        Switch(
                            checked = isAutoSync,
                            onCheckedChange = { viewModel.toggleAutoSync(it) },
                            modifier = Modifier.testTag("auto_sync_toggle")
                        )
                    }
                }

                // --- DATA CONTROLS SECTION ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2F3033).copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, Color(0xFF44474B).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Panel de Control",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E2E6)
                            )

                            Row {
                                if (records.isNotEmpty()) {
                                    TextButton(
                                        onClick = { viewModel.clearCache() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Vaciar", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))

                        ElevatedButton(
                            onClick = { viewModel.fetchWorkoutsFromHuawei() },
                            enabled = isHuaweiConnected && !isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fetch_workouts_button"),
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = Color(0xFFD0BCFF),
                                contentColor = Color(0xFF381E72),
                                disabledContainerColor = Color(0xFF2F3033)
                            )
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(color = Color(0xFF381E72), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Buscando en Huawei...")
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Importar de Huawei Health")
                            }
                        }

                        if (!isHuaweiConnected || records.isEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            // Elegant Mock generator seeder
                            OutlinedButton(
                                onClick = { viewModel.generateMockWorkouts() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_mocks_button"),
                                border = BorderStroke(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = Color(0xFFD0BCFF))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generar Entrenamientos de Prueba", color = Color(0xFFD0BCFF))
                            }
                        }
                    }
                }

                // --- WORKOUTS LIST SECTION ---
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "Pending Sync (${records.count { it.syncStatus != "SUCCESS" }})",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFFC4C6CF)
                    )
                    
                    if (records.isNotEmpty()) {
                        Text(
                            text = "Select All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFD0BCFF),
                            modifier = Modifier
                                .clickable { viewModel.toggleSelectAll(records) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (records.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                                tint = Color(0xFFC4C6CF).copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No hay entrenamientos cargados",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE2E2E6)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Conecta tus cuentas e importa las actividades o genera entrenamientos ficticios para ensayar la exportación GPX.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC4C6CF).copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Render dynamic training list items
                    // We are rendering inside verticalScroll parent, so we avoid nested LazyColumn crashes
                    // by manually mapping lists or using a static layout flow
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        records.forEach { record ->
                            WorkoutItemCard(
                                record = record,
                                isSelected = viewModel.selectedRecordIds.contains(record.id),
                                onSelect = { viewModel.toggleSelection(record.id) },
                                onSyncNow = {
                                    viewModel.selectedRecordIds.clear()
                                    viewModel.selectedRecordIds.add(record.id)
                                    viewModel.syncSelectedWorkouts()
                                },
                                isStravaConnected = isStravaConnected
                            )
                        }
                    }

                    // Bottom tall "Push to Strava" button
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.syncSelectedWorkouts() },
                        enabled = viewModel.selectedRecordIds.isNotEmpty() && !isSyncing && isStravaConnected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("sync_selection_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD0BCFF),
                            contentColor = Color(0xFF381E72),
                            disabledContainerColor = Color(0xFF2F3033).copy(alpha = 0.5f),
                            disabledContentColor = Color(0xFFC4C6CF).copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, Color(0xFF44474B).copy(alpha = 0.5f))
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(color = Color(0xFF381E72), modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Push to Strava (${viewModel.selectedRecordIds.size})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                // --- SYNC HISTORIC LOGS ---
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Historial de Sincronizaciones (Logs)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE2E2E6)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2F3033).copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, Color(0xFF44474B).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (logs.isEmpty()) {
                            Text(
                                text = "Sin transferencias realizadas todavía.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFC4C6CF).copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            logs.forEach { log ->
                                LogItemRow(
                                    log = log,
                                    isExpanded = expandedLogId == log.id,
                                    onClick = {
                                        expandedLogId = if (expandedLogId == log.id) null else log.id
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }

        // --- SOPHISTICATED NAV BAR MOCKUP ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(72.dp)
                .background(Color(0xFF2F3033))
                .border(BorderStroke(1.dp, Color(0xFF44474B)), RoundedCornerShape(0.dp))
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nav 1: Sync active state
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {}.padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Dashboard,
                        contentDescription = "Sync",
                        tint = Color(0xFFD0BCFF),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Sync", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color(0xFFD0BCFF))
                }

                // Nav 2: History de-accented state
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {}.padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "History",
                        tint = Color(0xFFC4C6CF).copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("History", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color(0xFFC4C6CF).copy(alpha = 0.6f))
                }

                // Nav 3: Settings trigger state
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { showSettingsDialog = true }.padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color(0xFFC4C6CF).copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Settings", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color(0xFFC4C6CF).copy(alpha = 0.6f))
                }
            }
        }

        // --- DEVELOPER API KEYS MODAL DIALOG ---
        if (showSettingsDialog) {
            DeveloperSettingsDialog(
                currentHwId = hwClientId,
                currentHwSecret = hwClientSecret,
                currentStrId = strClientId,
                currentStrSecret = strClientSecret,
                onDismiss = { showSettingsDialog = false },
                onSave = { hwId, hwSec, strId, strSec ->
                    viewModel.saveCredentials(hwId, hwSec, strId, strSec)
                    showSettingsDialog = false
                }
            )
        }
    }
}

@Composable
fun IntegrationRow(
    title: String,
    subtitle: String,
    isConnected: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onConnectMock: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isConnected) Color(0xFF381E72)
                    else Color(0xFF2F3033)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Link,
                contentDescription = null,
                tint = if (isConnected) Color(0xFFD0BCFF) else Color(0xFFC4C6CF)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE2E2E6)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (isConnected) Color(0xFFD0BCFF) else Color(0xFFC4C6CF).copy(alpha = 0.7f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (isConnected) {
                TextButton(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFF2B8B5))
                ) {
                    Text("Salir", fontSize = 12.sp)
                }
            } else {
                OutlinedButton(
                    onClick = onConnectMock,
                    modifier = Modifier.testTag("mock_$tag"),
                    border = BorderStroke(1.dp, Color(0xFFD0BCFF).copy(alpha = 0.3f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Simular", fontSize = 11.sp, color = Color(0xFFD0BCFF))
                }
                
                Button(
                    onClick = onConnect,
                    modifier = Modifier.testTag("real_$tag"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD0BCFF),
                        contentColor = Color(0xFF381E72)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Text("Conectar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutItemCard(
    record: ActivityRecordEntity,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onSyncNow: () -> Unit,
    isStravaConnected: Boolean
) {
    val durationMin = record.duration / (60 * 1000)
    val distanceKm = record.distance / 1000.0
    val formattedDistance = String.format(Locale.US, "%.2f km", distanceKm)
    
    val timeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val formattedDate = timeFormat.format(Date(record.startTime))

    val statusColor = when (record.syncStatus) {
        "SUCCESS" -> Color(0xFF81C784)
        "ERROR" -> Color(0xFFE57373)
        "SYNCING" -> Color(0xFFFFB74D)
        else -> Color(0xFFC4C6CF).copy(alpha = 0.6f)
    }

    val statusText = when (record.syncStatus) {
        "SUCCESS" -> "Sincronizado"
        "ERROR" -> "Reintentar"
        "SYNCING" -> "Subiendo..."
        else -> "Pendiente"
    }

    val icon = when (record.activityType) {
        1 -> Icons.Filled.DirectionsRun
        2 -> Icons.Filled.DirectionsBike
        3 -> Icons.Filled.Pool
        4 -> Icons.Filled.DirectionsWalk
        5 -> Icons.Filled.Terrain
        else -> Icons.Filled.FitnessCenter
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .testTag("workout_card_${record.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF381E72).copy(alpha = 0.3f)
            else Color(0xFF2F3033).copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) Color(0xFFD0BCFF).copy(alpha = 0.4f)
            else Color(0xFF44474B).copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelect() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color(0xFFD0BCFF),
                    uncheckedColor = Color(0xFF8E9199)
                )
            )

            Spacer(modifier = Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1D1B20)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFFD0BCFF),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
                    ),
                    color = Color(0xFFE2E2E6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4C6CF).copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Stats row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatChip(icon = Icons.Outlined.Timeline, text = formattedDistance)
                    StatChip(icon = Icons.Outlined.Timer, text = "${durationMin} m")
                    if (record.heartRate > 0) {
                        StatChip(icon = Icons.Outlined.FavoriteBorder, text = "${record.heartRate} bpm")
                    }
                    if (record.calories > 0) {
                        StatChip(icon = Icons.Outlined.LocalFireDepartment, text = "${record.calories.toInt()} kcal")
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (record.syncStatus != "SUCCESS" && record.syncStatus != "SYNCING") {
                    IconButton(
                        onClick = onSyncNow,
                        enabled = isStravaConnected,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("sync_single_${record.id}"),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFF1D1B20),
                            contentColor = Color(0xFFD0BCFF)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Sincronizar ahora",
                            tint = if (isStravaConnected) Color(0xFFD0BCFF) else Color(0xFFC4C6CF).copy(alpha = 0.25f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatChip(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF1D1B20))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(11.dp),
            tint = Color(0xFFC4C6CF)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = text,
            fontSize = 10.sp,
            color = Color(0xFFC4C6CF)
        )
    }
}

@Composable
fun LogItemRow(log: SyncLogEntity, isExpanded: Boolean, onClick: () -> Unit) {
    val dateStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
    val statusBullet = if (log.status == "SUCCESS") "🟢" else "🔴"
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20).copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(text = statusBullet, modifier = Modifier.padding(end = 6.dp))
                    Text(
                        text = log.activityName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E2E6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Text(
                    text = dateStr,
                    fontSize = 10.sp,
                    color = Color(0xFFC4C6CF).copy(alpha = 0.6f),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            
            if (isExpanded) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = Color(0xFF44474B).copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = log.details,
                    fontSize = 10.sp,
                    color = Color(0xFFC4C6CF),
                    lineHeight = 13.sp
                )
            }
        }
    }
}

@Composable
fun DeveloperSettingsDialog(
    currentHwId: String,
    currentHwSecret: String,
    currentStrId: String,
    currentStrSecret: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var hwId by remember { mutableStateOf(currentHwId) }
    var hwSec by remember { mutableStateOf(currentHwSecret) }
    var strId by remember { mutableStateOf(currentStrId) }
    var strSec by remember { mutableStateOf(currentStrSecret) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF2F3033)),
            border = BorderStroke(1.dp, Color(0xFF44474B))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Configuración APIs",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color(0xFFE2E2E6)
                )
                Text(
                    text = "Consolas de desarrollador de Huawei y Strava API.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4C6CF).copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                // --- Huawei setup ---
                Text("HUAWEI HEALTH KIT SETUP", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color(0xFFD0BCFF), letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = hwId,
                    onValueChange = { hwId = it },
                    label = { Text("Client ID (App ID)") },
                    modifier = Modifier.fillMaxWidth().testTag("hw_client_id_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFE2E2E6),
                        unfocusedTextColor = Color(0xFFE2E2E6),
                        focusedBorderColor = Color(0xFFD0BCFF),
                        unfocusedBorderColor = Color(0xFF44474B)
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = hwSec,
                    onValueChange = { hwSec = it },
                    label = { Text("Client Secret Key") },
                    modifier = Modifier.fillMaxWidth().testTag("hw_client_secret_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFE2E2E6),
                        unfocusedTextColor = Color(0xFFE2E2E6),
                        focusedBorderColor = Color(0xFFD0BCFF),
                        unfocusedBorderColor = Color(0xFF44474B)
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                // --- Strava setup ---
                Text("STRAVA DEVELOPER API SETUP", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color(0xFFD0BCFF), letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = strId,
                    onValueChange = { strId = it },
                    label = { Text("Client ID") },
                    modifier = Modifier.fillMaxWidth().testTag("strava_client_id_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFE2E2E6),
                        unfocusedTextColor = Color(0xFFE2E2E6),
                        focusedBorderColor = Color(0xFFD0BCFF),
                        unfocusedBorderColor = Color(0xFF44474B)
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = strSec,
                    onValueChange = { strSec = it },
                    label = { Text("Client Secret") },
                    modifier = Modifier.fillMaxWidth().testTag("strava_client_secret_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFE2E2E6),
                        unfocusedTextColor = Color(0xFFE2E2E6),
                        focusedBorderColor = Color(0xFFD0BCFF),
                        unfocusedBorderColor = Color(0xFF44474B)
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = Color(0xFFC4C6CF))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { onSave(hwId, hwSec, strId, strSec) },
                        modifier = Modifier.testTag("save_settings_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD0BCFF),
                            contentColor = Color(0xFF381E72)
                        )
                    ) {
                        Text("Guardar Cambios", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

