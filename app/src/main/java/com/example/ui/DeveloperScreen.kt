package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SupabaseCodeEntry
import com.example.ui.viewmodel.IptvViewModel

@Composable
fun DeveloperScreen(
    viewModel: IptvViewModel,
    modifier: Modifier = Modifier
) {
    val activeUsers by viewModel.activeUsersCount.collectAsState()
    val supabaseCodes by viewModel.supabaseCodes.collectAsState()
    val loadingDevMode by viewModel.loadingDevMode.collectAsState()
    
    // Diagnostic state flows
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsState()
    val latencyStatus by viewModel.networkLatency.collectAsState()
    val currentBuffer by viewModel.bufferSize.collectAsState()
    val customUA by viewModel.userAgent.collectAsState()
    val qualityLimit by viewModel.maxQualityLimit.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf<SupabaseCodeEntry?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf<SupabaseCodeEntry?>(null) }

    // Navigation and interactive collapse indicators
    var sectionDiagnosticsOpen by remember { mutableStateOf(true) }
    var sectionPlayerSettingsOpen by remember { mutableStateOf(false) }
    var sectionTerminalOpen by remember { mutableStateOf(true) }
    var sectionCodesOpen by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0F0E14))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        
        // --- LIVE METRICS HEADER (PULSATING MONITOR) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13111B)),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.25f), shape = RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "كونسول المطور المتطور",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "نظام المراقبة والتحكم المباشر بقواعد البيانات",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pulsating Green Core (Neon effect)
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFF4CAF50), shape = CircleShape)
                        )
                        Text(
                            text = "$activeUsers متصل",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }

        // --- SECTION 1: NETWORK DIAGNOSTIC TIMINGS (COLLAPSIBLE) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161421)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sectionDiagnosticsOpen = !sectionDiagnosticsOpen }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null, tint = Color(0xFF03A9F4))
                        Text(
                            text = "سرعة الاستجابة وفحص الاتصال",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = if (sectionDiagnosticsOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }

                AnimatedVisibility(visible = sectionDiagnosticsOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("قياس اختبار بنج السيرفر:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                Text(
                                    text = latencyStatus ?: "غير مجرى",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (latencyStatus?.contains("ممتاز") == true) Color(0xFF4CAF50) else Color(0xFFFF9800)
                                )
                            }
                            Button(
                                onClick = { viewModel.runLatencyDiagnostic() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF03A9F4)),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text("تشغيل الفحص المباشر", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 2: PLAYER / EXOPLAYER AUDIO - VIDEO CONFIGURATIONS (COLLAPSIBLE) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161421)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sectionPlayerSettingsOpen = !sectionPlayerSettingsOpen }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SettingsInputComponent, contentDescription = null, tint = Color(0xFFE040FB))
                        Text(
                            text = "إعدادات تشغيل الفيديو المتقدمة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = if (sectionPlayerSettingsOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }

                AnimatedVisibility(visible = sectionPlayerSettingsOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Buffer setting capsules
                        Text("مخزن حجم الذاكرة المؤقتة (ExoPlayer Buffer):", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "low" to "سريع ⚡ (عادي)",
                                "normal" to "تلقائي ⚙️ (افتراضي)",
                                "high" to "جودة كاملة 🍿 (أقصى استقرار)"
                            ).forEach { (key, label) ->
                                val selected = currentBuffer == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color(0xFFFF5722) else Color(0xFF262335))
                                        .clickable { viewModel.setBufferSize(key) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                        }

                        // Quality Switcher Custom
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تحديد الجودة القصوى بـ Full HD 1080p", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text("يحد من سحب وعرض قنوات 4K لتقليل استهلاك الإنترنت والرامات", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.4f))
                            }
                            Switch(
                                checked = qualityLimit,
                                onCheckedChange = { viewModel.toggleQualityLimit() },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFF5722), checkedTrackColor = Color(0xFFFF5722).copy(alpha = 0.4f))
                            )
                        }

                        // User Agent custom settings
                        Text("معرف العميل للبث (User-Agent HTTP Header):", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        OutlinedTextField(
                            value = customUA,
                            onValueChange = { viewModel.setUserAgent(it) },
                            textStyle = MaterialTheme.typography.bodySmall,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFFF5722),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.15f)
                            ),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(onClick = { viewModel.setUserAgent("Mozilla/5.0 VLC/3.0.18") }) {
                                Text("تطبيق VLC", fontSize = 11.sp, color = Color(0xFFFF5722))
                            }
                            TextButton(onClick = { viewModel.setUserAgent("SmartTV IPTV Player Pro") }) {
                                Text("تطبيق تلفاز ذكي", fontSize = 11.sp, color = Color(0xFFFF5722))
                            }
                            TextButton(onClick = { viewModel.setUserAgent("Mozilla/5.0 (Linux; Android) LoopIPTV/2.4") }) {
                                Text("الافتراضي للتطبيق", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 3: SYSTEM CONSOLE EVENT LOGGER (COLLAPSIBLE) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161421)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sectionTerminalOpen = !sectionTerminalOpen }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, tint = Color(0xFF4CAF50))
                        Text(
                            text = "سجل الأحداث والتشخيص البرمجي (مباشر)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = if (sectionTerminalOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }

                AnimatedVisibility(visible = sectionTerminalOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Monospaced terminal black box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF07060A))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                reverseLayout = true
                            ) {
                                // Render events array inside terminal
                                items(diagnosticLogs.reversed()) { log ->
                                    Text(
                                        text = log,
                                        color = Color(0xFF81C784),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { viewModel.clearDiagnosticLogs() }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("مسح السجل", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 4: REAL DATABASE SYNC CRUD CHANNELS CODES (COLLAPSIBLE) ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161421)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sectionCodesOpen = !sectionCodesOpen }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = Color(0xFFFFC107))
                        Text(
                            text = "إدارة ومزامنة أكواد Xtream",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Icon(
                        imageVector = if (sectionCodesOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }

                AnimatedVisibility(visible = sectionCodesOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "أكواد الاتصال الحالية بقاعدة البيانات:",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text("أضف كود جديد", fontSize = 12.sp)
                                }
                            }
                        }

                        if (loadingDevMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color(0xFFFF5722))
                            }
                        } else if (supabaseCodes.isEmpty()) {
                            Text(
                                "لا توجد أكواد مسجلة بقاعدة ببيانات السحابة!",
                                color = Color.White.copy(alpha = 0.4f),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                supabaseCodes.forEach { entry ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF221F32)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.VpnKey, null, tint = Color(0xFFFF5722), modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "كود: ${entry.code}",
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White
                                                    )
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    IconButton(
                                                        onClick = { showEditDialog = entry },
                                                        modifier = Modifier.size(28.dp),
                                                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.05f))
                                                    ) {
                                                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                    IconButton(
                                                        onClick = { showDeleteConfirmDialog = entry },
                                                        modifier = Modifier.size(28.dp),
                                                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Red.copy(alpha = 0.12f))
                                                    ) {
                                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }

                                            Divider(color = Color.White.copy(alpha = 0.04f), modifier = Modifier.padding(vertical = 8.dp))

                                            Text("سيرفر: ${entry.host}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                            Text("مستخدم: ${entry.username}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                            Text("رمز السري: ${entry.password}", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }

    // --- DIALOGS FOR CLOUD DATABASE EDITING ---
    if (showAddDialog) {
        var newCode by remember { mutableStateOf("") }
        var newHost by remember { mutableStateOf("") }
        var newUser by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضـافة كود تفعيل جديد", color = Color.White, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newCode,
                        onValueChange = { newCode = it },
                        label = { Text("رمز الكود التفعيلي") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newHost,
                        onValueChange = { newHost = it },
                        label = { Text("رابط الهوست السيرفر (Host)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUser,
                        onValueChange = { newUser = it },
                        label = { Text("اسم المستخدم للاتصال") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text("الرقم السري للاتصال") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCode.isNotBlank() && newHost.isNotBlank() && newUser.isNotBlank() && newPass.isNotBlank()) {
                            viewModel.addDeveloperCode(newCode.trim(), newHost.trim(), newUser.trim(), newPass.trim())
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
                ) {
                    Text("إضافة ومزامنة بقاعدة البيانات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء", color = Color.White.copy(alpha = 0.5f))
                }
            },
            containerColor = Color(0xFF1E1C29),
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (showEditDialog != null) {
        val entry = showEditDialog!!
        var editedHost by remember { mutableStateOf(entry.host) }
        var editedUser by remember { mutableStateOf(entry.username) }
        var editedPass by remember { mutableStateOf(entry.password) }

        AlertDialog(
            onDismissRequest = { showEditDialog = null },
            title = { Text("تعديل الكود: ${entry.code}", color = Color.White, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editedHost,
                        onValueChange = { editedHost = it },
                        label = { Text("رابط خادم الاتصال (Host)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedUser,
                        onValueChange = { editedUser = it },
                        label = { Text("اسم المستخدم") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editedPass,
                        onValueChange = { editedPass = it },
                        label = { Text("كلمة المرور") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFFF5722)),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedHost.isNotBlank() && editedUser.isNotBlank() && editedPass.isNotBlank()) {
                            viewModel.updateDeveloperCode(entry.code, editedHost.trim(), editedUser.trim(), editedPass.trim())
                            showEditDialog = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722))
                ) {
                    Text("حفظ ومزامنة بقاعدة البيانات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = null }) {
                    Text("إلغاء", color = Color.White.copy(alpha = 0.5f))
                }
            },
            containerColor = Color(0xFF1E1C29),
            shape = MaterialTheme.shapes.extraLarge
        )
    }

    if (showDeleteConfirmDialog != null) {
        val entry = showDeleteConfirmDialog!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = null },
            title = { Text("تأكيد حـذف الكود", color = Color.White, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
            text = {
                Text(
                    "هل أنت متأكد من رغبتك في حذف الكود [${entry.code}] وقيم اتصاله نهائياً من قاعدة بيانات Supabase؟ ستفقد الأجهزة إتصالها بهذا الحساب فوراً.",
                    color = Color.White.copy(alpha = 0.7f)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeDeveloperCode(entry.code)
                        showDeleteConfirmDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("حـذف نهائياً")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = null }) {
                    Text("إلغاء", color = Color.White.copy(alpha = 0.5f))
                }
            },
            containerColor = Color(0xFF1E1C29),
            shape = MaterialTheme.shapes.extraLarge
        )
    }
}
