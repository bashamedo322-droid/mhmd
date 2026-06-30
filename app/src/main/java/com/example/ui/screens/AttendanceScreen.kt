package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Attendance
import com.example.ui.TranslationHelper
import com.example.ui.viewmodel.HRViewModel
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.core.*

// CameraX and ML Kit QR scanner imports
import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import android.webkit.WebView
import android.webkit.WebChromeClient
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.app.Activity

@Composable
fun AttendanceScreen(viewModel: HRViewModel) {
    val isArabic by viewModel.currentLanguage.collectAsState()
    val role by viewModel.currentUserRole.collectAsState()
    val employeeUser by viewModel.currentEmployeeUser.collectAsState()
    val allAttendanceLogs by viewModel.attendance.collectAsState()

    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    // Simulator Settings
    var isInsideGeofence by remember { mutableStateOf(true) }
    var showQrCameraSim by remember { mutableStateOf(false) }
    var qrActionType by remember { mutableStateOf("check_in") } // "check_in" or "check_out"
    var scanCompleted by remember { mutableStateOf(false) }
    var qrScanState by remember { mutableStateOf("scanning") } // "scanning", "success", "failure"
    var qrScanResultMsg by remember { mutableStateOf("") }
    
    // Out of Bounds Confirmation
    var showOutOfBoundsConfirmDialog by remember { mutableStateOf(false) }
    var outOfBoundsActionType by remember { mutableStateOf("check_in") } // "check_in" or "check_out"

    // GPS and Real Geofencing States
    var gpsMode by remember { mutableStateOf("simulated") } // "simulated", "real_gps", "browser_api"
    val isRealGpsMode = gpsMode == "real_gps"
    var realLocation by remember { mutableStateOf<Location?>(null) }
    var realDistanceInMeters by remember { mutableStateOf<Float?>(null) }
    var isLoadingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    // Browser Geolocation API States
    var browserLocation by remember { mutableStateOf<Location?>(null) }
    var browserDistanceInMeters by remember { mutableStateOf<Float?>(null) }
    var isLoadingBrowserGps by remember { mutableStateOf(false) }
    var browserGpsError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<android.webkit.WebView?>(null) }

    val browserGeoHtml = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <script>
                function requestGeo() {
                    if (navigator.geolocation) {
                        navigator.geolocation.getCurrentPosition(
                            function(position) {
                                var lat = position.coords.latitude;
                                var lng = position.coords.longitude;
                                if (window.AndroidBridge) {
                                    window.AndroidBridge.onLocation(lat, lng);
                                }
                            },
                            function(error) {
                                var msg = "Error: ";
                                switch(error.code) {
                                    case error.PERMISSION_DENIED:
                                        msg += "Permission denied.";
                                        break;
                                    case error.POSITION_UNAVAILABLE:
                                        msg += "Position unavailable.";
                                        break;
                                    case error.TIMEOUT:
                                        msg += "Timeout.";
                                        break;
                                    default:
                                        msg += "Unknown error.";
                                }
                                if (window.AndroidBridge) {
                                    window.AndroidBridge.onErrorMsg(msg);
                                }
                            },
                            { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
                        );
                    } else {
                        if (window.AndroidBridge) {
                            window.AndroidBridge.onErrorMsg("Geolocation is not supported by this browser.");
                        }
                    }
                }
            </script>
        </head>
        <body>
            <h3>Nexora Geolocation Bridge</h3>
        </body>
        </html>
        """.trimIndent()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineLocationGranted || coarseLocationGranted) {
            // Fetch immediately upon permission granted
        } else {
            gpsError = if (isArabic) "تم رفض إذن الوصول للموقع الجغرافي" else "Location permission denied"
            browserGpsError = if (isArabic) "تم رفض إذن الوصول للموقع الجغرافي" else "Location permission denied"
        }
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // Riyadh coordinate simulation
    val officeLat = 24.7136
    val officeLng = 46.6753
    val simulatedLat = if (isInsideGeofence) 24.7137 else 24.7554
    val simulatedLng = if (isInsideGeofence) 46.6754 else 46.6998

    val activeLat = when (gpsMode) {
        "real_gps" -> realLocation?.latitude ?: simulatedLat
        "browser_api" -> browserLocation?.latitude ?: simulatedLat
        else -> simulatedLat
    }

    val activeLng = when (gpsMode) {
        "real_gps" -> realLocation?.longitude ?: simulatedLng
        "browser_api" -> browserLocation?.longitude ?: simulatedLng
        else -> simulatedLng
    }

    val geofenceRadiusMeters = 200.0f
    val activeIsInsideGeofence = when (gpsMode) {
        "real_gps" -> realDistanceInMeters?.let { it <= geofenceRadiusMeters } ?: false
        "browser_api" -> browserDistanceInMeters?.let { it <= geofenceRadiusMeters } ?: false
        else -> isInsideGeofence
    }

    fun fetchRealLocation() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            return
        }

        isLoadingGps = true
        gpsError = null

        try {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                CancellationTokenSource().token
            ).addOnSuccessListener { location: Location? ->
                isLoadingGps = false
                if (location != null) {
                    realLocation = location
                    val officeLoc = Location("Office").apply {
                        latitude = officeLat
                        longitude = officeLng
                    }
                    val distance = location.distanceTo(officeLoc)
                    realDistanceInMeters = distance
                } else {
                    gpsError = if (isArabic) "لم يتم العثور على موقع نشط. يرجى التأكد من تفعيل GPS." else "No active location found. Please make sure GPS is enabled."
                }
            }.addOnFailureListener { e ->
                isLoadingGps = false
                gpsError = e.localizedMessage ?: "GPS Error"
            }
        } catch (e: SecurityException) {
            isLoadingGps = false
            gpsError = e.localizedMessage ?: "Security Error"
        }
    }

    // Auto-fetch if user switches to Real GPS mode
    LaunchedEffect(isRealGpsMode) {
        if (isRealGpsMode) {
            fetchRealLocation()
        }
    }

    LaunchedEffect(showQrCameraSim) {
        if (showQrCameraSim) {
            qrScanState = "scanning"
            qrScanResultMsg = ""
            if (!hasCameraPermission) {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    // Computed Logs depending on Role
    val displayLogs = if (role == "Employee" && employeeUser != null) {
        allAttendanceLogs.filter { it.employeeId == employeeUser!!.id }
    } else {
        allAttendanceLogs
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Offscreen WebView Bridge for Browser Geolocation API
        item {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webChromeClient = object : WebChromeClient() {
                            override fun onGeolocationPermissionsShowPrompt(
                                origin: String?,
                                callback: GeolocationPermissions.Callback?
                            ) {
                                callback?.invoke(origin, true, false)
                            }
                        }
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun onLocation(lat: Double, lng: Double) {
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    browserLocation = Location("Browser").apply {
                                        latitude = lat
                                        longitude = lng
                                    }
                                    val officeLoc = Location("Office").apply {
                                        latitude = officeLat
                                        longitude = officeLng
                                    }
                                    browserDistanceInMeters = browserLocation?.distanceTo(officeLoc)
                                    isLoadingBrowserGps = false
                                    browserGpsError = null
                                }
                            }

                            @JavascriptInterface
                            fun onErrorMsg(error: String) {
                                android.os.Handler(android.os.Looper.getMainLooper()).post {
                                    browserGpsError = error
                                    isLoadingBrowserGps = false
                                }
                            }
                        }, "AndroidBridge")
                        
                        loadDataWithBaseURL("https://localhost", browserGeoHtml, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                modifier = Modifier.size(1.dp) // hidden but active
            )
        }
        // Corporate QR Code Station for Admin & HR
        if (role == "Admin" || role == "HR") {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.QrCode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isArabic) "محطة الـ QR للفرع (الرياض)" else "Branch QR Station (Riyadh)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isArabic) "رمز التحقق المعتمد لتسجيل الحضور" else "Authorized corporate sign-in badge",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = if (isArabic) 
                                "اعرض رمز الـ QR هذا في مقر العمل ليتسنى للموظفين مسحه ضوئياً وتسجيل الحضور والانصراف فورياً."
                                else "Display this official QR Code at the entrance/desk. Employees can scan it from their devices to register attendance.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BeautifulQrCodeView(
                                text = "NEXORA_OFFICE_HQ",
                                modifier = Modifier.size(180.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isArabic) 
                                    "الرمز المرمز آمن: NEXORA_OFFICE_HQ (موقع مشفر)" 
                                    else "Secure Encoded Value: NEXORA_OFFICE_HQ (Encrypted Location)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // GPS Geofence Check section for Employees
        if (role == "Employee" && employeeUser != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "حالة الموقع والتحقق الجغرافي (GPS)" else "GPS Geofencing Verification",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Mode Selector: Real GPS vs Simulator vs Browser Geolocation API
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = { gpsMode = "simulated" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gpsMode == "simulated") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (gpsMode == "simulated") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isArabic) "محاكاة" else "Simulated",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { gpsMode = "real_gps" },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gpsMode == "real_gps") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (gpsMode == "real_gps") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isArabic) "GPS فعلي" else "Real GPS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { gpsMode = "browser_api" },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gpsMode == "browser_api") MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (gpsMode == "browser_api") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isArabic) "المتصفح" else "Browser API",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Boundary Alert Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (activeIsInsideGeofence) Color(0xFF10B981).copy(alpha = 0.12f)
                                    else Color(0xFFEF4444).copy(alpha = 0.12f)
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeIsInsideGeofence) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                                contentDescription = null,
                                tint = if (activeIsInsideGeofence) Color(0xFF10B981) else Color(0xFFEF4444)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeIsInsideGeofence) {
                                        if (isArabic) "أنت داخل النطاق الجغرافي المعتمد للفرع" else "Within Authorized Branch Geofence"
                                    } else {
                                        if (isArabic) "أنت خارج نطاق العمل المسموح به" else "Outside Branch Geofence Boundary"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeIsInsideGeofence) Color(0xFF10B981) else Color(0xFFEF4444)
                                )
                                Text(
                                    text = "${TranslationHelper.get("gps_coordinates", isArabic)}: ${"%.5f".format(activeLat)}, ${"%.5f".format(activeLng)}",
                                    fontSize = 11.sp,
                                    color = if (activeIsInsideGeofence) Color(0xFF047857) else Color(0xFFB91C1C)
                                )
                            }
                        }

                        // Interactive Geofence Map Radar Component
                        GpsGeofenceVisualizer(
                            officeLat = officeLat,
                            officeLng = officeLng,
                            userLat = activeLat,
                            userLng = activeLng,
                            geofenceRadiusMeters = geofenceRadiusMeters,
                            isInside = activeIsInsideGeofence,
                            isArabic = isArabic
                        )

                        // Mode-specific options
                        when (gpsMode) {
                            "simulated" -> {
                                // Simulation mode controls
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "محاكاة الموقع (مكتبي / خارج الفرع):" else "Simulation (At Office / Outside):",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (isInsideGeofence) {
                                                if (isArabic) "بالمكتب" else "At Office"
                                            } else {
                                                if (isArabic) "خارج النطاق" else "Outside"
                                            },
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isInsideGeofence) Color(0xFF10B981) else Color(0xFFEF4444)
                                        )

                                        Switch(
                                            checked = isInsideGeofence,
                                            onCheckedChange = { isInsideGeofence = it },
                                            thumbContent = {
                                                Icon(
                                                    imageVector = if (isInsideGeofence) Icons.Default.HomeWork else Icons.Default.DirectionsWalk,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(SwitchDefaults.IconSize)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            "real_gps" -> {
                                // Real GPS mode controls
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "إعدادات تحديد الموقع الفعلي:" else "Real GPS Options:",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        // Locate button
                                        Button(
                                            onClick = { fetchRealLocation() },
                                            enabled = !isLoadingGps,
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = MaterialTheme.colorScheme.onSecondary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            if (isLoadingGps) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    color = MaterialTheme.colorScheme.onSecondary,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isArabic) "تحديث الموقع" else "Locate Me",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (gpsError != null) {
                                        Text(
                                            text = gpsError!!,
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    realDistanceInMeters?.let { distance ->
                                        val distanceText = if (distance < 1000f) {
                                            if (isArabic) "تبعد مسافة %.1f متر من مقر الفرع".format(distance) else "%.1f meters from branch center".format(distance)
                                        } else {
                                            if (isArabic) "تبعد مسافة %.2f كيلومتر من مقر الفرع".format(distance / 1000f) else "%.2f km from branch center".format(distance / 1000f)
                                        }
                                        
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.LinearScale,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = distanceText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (isArabic) {
                                            "مقر الفرع المعتمد: الرياض، حي المروج (نطاق السماح: 200 متر)"
                                        } else {
                                            "Branch Location: Riyadh, Al Murooj (Allowed Radius: 200m)"
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            "browser_api" -> {
                                // Browser Geolocation API controls
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "تحديد الموقع عبر المتصفح:" else "Browser Geolocation API:",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        // Capture button (triggers WebView JS function)
                                        Button(
                                            onClick = {
                                                isLoadingBrowserGps = true
                                                browserGpsError = null
                                                // Trigger Javascript inside our offscreen WebView
                                                webViewRef?.loadUrl("javascript:requestGeo()")
                                            },
                                            enabled = !isLoadingBrowserGps,
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            if (isLoadingBrowserGps) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isArabic) "جلب الموقع" else "Get Location",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (browserGpsError != null) {
                                        Text(
                                            text = browserGpsError!!,
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    browserDistanceInMeters?.let { distance ->
                                        val distanceText = if (distance < 1000f) {
                                            if (isArabic) "تبعد مسافة %.1f متر من مقر الفرع".format(distance) else "%.1f meters from branch center".format(distance)
                                        } else {
                                            if (isArabic) "تبعد مسافة %.2f كيلومتر من مقر الفرع".format(distance / 1000f) else "%.2f km from branch center".format(distance / 1000f)
                                        }
                                        
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.LinearScale,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = distanceText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (isArabic) {
                                            "يتم الاتصال بالمتصفح لاستدعاء Geolocation API وجلب الإحداثيات الفعلية لبيئة التشغيل."
                                        } else {
                                            "Calls the W3C Geolocation API in your browser engine to capture precise client coordinates."
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }


                        // GPS Trigger Buttons (Check-in / Check-out)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (activeIsInsideGeofence) {
                                        viewModel.checkIn(employeeUser!!, activeLat, activeLng)
                                    } else {
                                        outOfBoundsActionType = "check_in"
                                        showOutOfBoundsConfirmDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("check_in_gps_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeIsInsideGeofence) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (activeIsInsideGeofence) {
                                            if (isArabic) "تسجيل دخول" else "Check In"
                                        } else {
                                            if (isArabic) "تسجيل دخول (خارج النطاق)" else "Check In (Out of Bounds)"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    if (activeIsInsideGeofence) {
                                        viewModel.checkOut(employeeUser!!, activeLat, activeLng)
                                    } else {
                                        outOfBoundsActionType = "check_out"
                                        showOutOfBoundsConfirmDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("check_out_gps_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (activeIsInsideGeofence) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                )
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (activeIsInsideGeofence) {
                                            if (isArabic) "تسجيل انصراف" else "Check Out"
                                        } else {
                                            if (isArabic) "تسجيل انصراف (خارج النطاق)" else "Check Out (Out of Bounds)"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Smart QR Code Scanner Component
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), 
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        if (showOutOfBoundsConfirmDialog) {
                            AlertDialog(
                                onDismissRequest = { showOutOfBoundsConfirmDialog = false },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(36.dp)
                                    )
                                },
                                title = {
                                    Text(
                                        text = if (isArabic) "تنبيه: خارج الحدود الجغرافية" else "Warning: Out of Geofence",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        textAlign = TextAlign.Center
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (isArabic) {
                                            "أنت متواجد حالياً خارج النطاق الجغرافي المسموح به لمقر الشركة. هل ترغب بالتسجيل كحالة استثنائية؟\n\nسيقوم النظام فوراً بإرسال إشعار داخلي للمدير مع تنبيه بريدي تلقائي يحتوي على إحداثيات موقعك الفعلي والمسافة للتأكد والموافقة."
                                        } else {
                                            "You are currently outside the permitted office geofence. Do you want to register anyway as an exception?\n\nThe system will immediately send an internal alert and an automated email to your manager containing your precise coordinates and distance for review."
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showOutOfBoundsConfirmDialog = false
                                            if (outOfBoundsActionType == "check_in") {
                                                viewModel.checkIn(employeeUser!!, activeLat, activeLng, forceOutOfBounds = true)
                                            } else {
                                                viewModel.checkOut(employeeUser!!, activeLat, activeLng, forceOutOfBounds = true)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "نعم، تسجيل الاستثناء" else "Yes, Register Exception",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = { showOutOfBoundsConfirmDialog = false }
                                    ) {
                                        Text(
                                            text = if (isArabic) "إلغاء" else "Cancel",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                        
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.QrCodeScanner,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isArabic) "بوابة الـ QR للموظفين" else "Employee QR Portal",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isArabic) "تسجيل آمن وسريع داخل المقر" else "Secure & instant branch scanning",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Status Badge
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(Color(0xFF2DD4BF), CircleShape)
                                        )
                                        Text(
                                            text = if (isArabic) "نشط" else "Active",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }

                            // Description of company's code
                            Text(
                                text = if (isArabic) 
                                    "يمكنك الآن مسح رمز الاستجابة السريعة (QR Code) المثبّت في مكاتب أو فروع الشركة لتأكيد حضورك وانصرافك بشكل فوري كبديل للبصمة الجغرافية."
                                    else "You can scan the official QR Code displayed at company offices or branch stations to instantly register your daily attendance or departure.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                lineHeight = 15.sp
                            )

                            // Side-by-side Check-In and Check-Out Scanner Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Check-In via QR Button
                                Button(
                                    onClick = {
                                        qrActionType = "check_in"
                                        showQrCameraSim = true
                                        scanCompleted = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("qr_check_in_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Login, 
                                            contentDescription = null, 
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "حضور بالـ QR" else "QR Check-In", 
                                            fontSize = 11.sp, 
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Check-Out via QR Button
                                Button(
                                    onClick = {
                                        qrActionType = "check_out"
                                        showQrCameraSim = true
                                        scanCompleted = false
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("qr_check_out_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Logout, 
                                            contentDescription = null, 
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isArabic) "انصراف بالـ QR" else "QR Check-Out", 
                                            fontSize = 11.sp, 
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Title for Logs
        item {
            Text(
                text = TranslationHelper.get("attendance_history", isArabic),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Logs listing
        if (displayLogs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isArabic) "لا توجد سجلات حضور مسجلة حالياً" else "No attendance logs found",
                            color = MaterialTheme.colorScheme.outline,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(displayLogs) { log ->
                AttendanceLogItemCard(log = log, isArabic = isArabic)
            }
        }
    }

    // QR Code Simulated / Real Camera Overlay Dialog
    if (showQrCameraSim) {
        val isCheckingIn = qrActionType == "check_in"
        val themeColor = if (isCheckingIn) Color(0xFF2DD4BF) else Color(0xFFF97316)
        
        Dialog(
            onDismissRequest = { showQrCameraSim = false }
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0F172A), // Dark slate background for premium feel
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .border(1.dp, themeColor.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (qrScanState == "scanning") {
                        Text(
                            text = if (isCheckingIn) {
                                if (isArabic) "مسح الـ QR لتسجيل الحضور" else "Scan QR to Check In"
                            } else {
                                if (isArabic) "مسح الـ QR لتسجيل الانصراف" else "Scan QR to Check Out"
                            },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
     
                        // Scanning Scope (Camera preview or Simulation UI)
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .border(width = 3.dp, color = themeColor, shape = RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasCameraPermission) {
                                // Real Camera preview using browser webcam feed redirected via emulator
                                CameraQrScannerView(
                                    onQrCodeScanned = { qrValue ->
                                        if (qrValue == "NEXORA_OFFICE_HQ" || qrValue.contains("NEXORA")) {
                                            if (activeIsInsideGeofence) {
                                                qrScanState = "success"
                                                if (employeeUser != null) {
                                                    if (isCheckingIn) {
                                                        viewModel.checkIn(employeeUser!!, activeLat, activeLng, isQr = true)
                                                    } else {
                                                        viewModel.checkOut(employeeUser!!, activeLat, activeLng, isQr = true)
                                                    }
                                                }
                                            } else {
                                                qrScanState = "geo_failure"
                                                qrScanResultMsg = "Latitude: ${"%.5f".format(activeLat)}, Longitude: ${"%.5f".format(activeLng)}"
                                            }
                                        } else {
                                            qrScanState = "failure"
                                            qrScanResultMsg = qrValue
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                // QR Code Vector Design inside scanner
                                Box(
                                    modifier = Modifier
                                        .size(130.dp)
                                        .background(Color.White, RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.QrCode, 
                                        contentDescription = null, 
                                        tint = Color.Black, 
                                        modifier = Modifier.size(110.dp)
                                    )
                                }
                            }
     
                            // Animated scanning line
                            val infiniteTransition = rememberInfiniteTransition(label = "scan")
                            val scanOffset by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 240f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "scan_offset"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .offset(y = (scanOffset - 120).dp)
                                    .background(themeColor)
                            )
                        }
     
                        // Bottom helper message / request trigger / quick check-in simulation
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!hasCameraPermission) {
                                Text(
                                    text = if (isArabic) "يرجى منح صلاحية الكاميرا للمسح الفعلي" else "Please grant camera permission for real scanning",
                                    color = Color.Gray,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "طلب إذن الكاميرا" else "Request Camera Permission",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isArabic) "وجه الكاميرا نحو رمز الدخول للشركة" else "Point camera at company's QR code",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
     
                            // Success simulation button
                            Button(
                                onClick = {
                                    if (activeIsInsideGeofence) {
                                        qrScanState = "success"
                                        if (employeeUser != null) {
                                            if (isCheckingIn) {
                                                viewModel.checkIn(employeeUser!!, activeLat, activeLng, isQr = true)
                                            } else {
                                                viewModel.checkOut(employeeUser!!, activeLat, activeLng, isQr = true)
                                            }
                                        }
                                    } else {
                                        qrScanState = "geo_failure"
                                        qrScanResultMsg = "Latitude: ${"%.5f".format(activeLat)}, Longitude: ${"%.5f".format(activeLng)}"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themeColor,
                                    contentColor = Color(0xFF0F172A)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (isCheckingIn) {
                                            if (isArabic) "محاكاة التقاط الرمز الصحيح" else "Simulate Valid QR Check-In"
                                        } else {
                                            if (isArabic) "محاكاة التقاط الرمز الصحيح" else "Simulate Valid QR Check-Out"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // Failure simulation button
                            Button(
                                onClick = {
                                    qrScanState = "failure"
                                    qrScanResultMsg = "HTTPS://WWW.COCA-COLA.COM/AR"
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFEF4444),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (isArabic) "محاكاة التقاط رمز خاطئ" else "Simulate Invalid QR Code",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else if (qrScanState == "success") {
                        // SUCCESS UI
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981).copy(alpha = 0.15f))
                                    .border(2.dp, Color(0xFF10B981), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            Text(
                                text = if (isArabic) "تم تسجيل حضورك بنجاح" else "Access Granted",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )

                            Text(
                                text = if (isArabic) {
                                    "تم التحقق بنجاح وتأكيد موقعك عبر رمز الـ QR الآمن للفرع."
                                } else {
                                    "Your attendance was securely registered using Nexora Authorized QR Station."
                                },
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF1E293B)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "الموظف:" else "Staff Member:", color = Color.Gray, fontSize = 11.sp)
                                        Text(
                                            text = if (isArabic) (employeeUser?.nameAr ?: "") else (employeeUser?.nameEn ?: ""),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "العملية:" else "Action:", color = Color.Gray, fontSize = 11.sp)
                                        Text(
                                            text = if (isCheckingIn) (if (isArabic) "تسجيل دخول" else "Check In") else (if (isArabic) "تسجيل انصراف" else "Check Out"),
                                            color = themeColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "قناة المسح:" else "Channel:", color = Color.Gray, fontSize = 11.sp)
                                        Text(
                                            text = "Secure QR-Portal",
                                            color = Color.LightGray,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "حالة الأمان:" else "Security Status:", color = Color.Gray, fontSize = 11.sp)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(10.dp))
                                            Text(
                                                text = if (isArabic) "مشفر (AES-256)" else "Encrypted & Saved",
                                                color = Color(0xFF10B981),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { showQrCameraSim = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF10B981),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "تم" else "Done",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else if (qrScanState == "geo_failure") {
                        // GEOLOCATION FAILURE UI
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.15f))
                                    .border(2.dp, Color(0xFFEF4444), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.GpsOff,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            Text(
                                text = if (isArabic) "فشل التحقق من الموقع الجغرافي" else "Location Check Failed",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )

                            Text(
                                text = if (isArabic) {
                                    "تم مسح الرمز التعريفي المعتمد بنجاح، ولكن تعذر تسجيل الحضور لأنك متواجد خارج النطاق الجغرافي المعتمد للشركة."
                                } else {
                                    "The corporate QR badge is valid, but your check-in was blocked because your coordinates are outside the authorized office boundary."
                                },
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF1E293B)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "الموقع المطلوب:" else "Required Office:", color = Color.Gray, fontSize = 11.sp)
                                        Text(
                                            text = "${"%.4f".format(officeLat)}, ${"%.4f".format(officeLng)}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "موقعك الحالي:" else "Your Coordinates:", color = Color.Gray, fontSize = 11.sp)
                                        Text(
                                            text = "${"%.4f".format(activeLat)}, ${"%.4f".format(activeLng)}",
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = if (isArabic) "حالة الأمان الجغرافي:" else "Geofence Status:", color = Color.Gray, fontSize = 11.sp)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(10.dp))
                                            Text(
                                                text = if (isArabic) "خارج النطاق المعتمد" else "Outside Office (Blocked)",
                                                color = Color(0xFFEF4444),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { qrScanState = "scanning" },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.15f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.2f).height(48.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "إعادة المحاولة" else "Try Again",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Button(
                                    onClick = { showQrCameraSim = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "إغلاق" else "Close",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // FAILURE UI
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.15f))
                                    .border(2.dp, Color(0xFFEF4444), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            Text(
                                text = if (isArabic) "رمز QR غير صالح" else "Invalid QR Code",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )

                            Text(
                                text = if (isArabic) {
                                    "رمز الاستجابة الذي تم مسحه غير مسجل كبوابة دخول معتمدة للشركة. يرجى مسح رمز الـ QR الرسمي للشركة."
                                } else {
                                    "The scanned QR code is not recognized as a registered corporate entry key."
                                },
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "الرمز الملتقط:" else "Scanned Value:",
                                    color = Color.Gray,
                                    fontSize = 11.sp
                                )
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFF1E293B)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = qrScanResultMsg,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = Color(0xFFEF4444),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { qrScanState = "scanning" },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.15f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.2f).height(48.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "إعادة المحاولة" else "Try Again",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                Button(
                                    onClick = { showQrCameraSim = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFEF4444),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "إغلاق" else "Close",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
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

@Composable
fun AttendanceLogItemCard(log: Attendance, isArabic: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Name/Code & Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isArabic) log.employeeNameAr else log.employeeNameEn,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = log.employeeCode,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Format Date nicely
                Text(
                    text = log.date,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.05f))

            // Timings and metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFF10B981))
                        Text(
                            text = "${TranslationHelper.get("check_in_at", isArabic)} ${log.checkInTime}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFFEF4444))
                        Text(
                            text = "${TranslationHelper.get("check_out_at", isArabic)} ${log.checkOutTime ?: TranslationHelper.get("not_checked_out", isArabic)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (log.checkOutTime == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Badges Column
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (log.checkOutTime != null) {
                        Text(
                            text = "${TranslationHelper.get("working_hours_count", isArabic)} ${log.workingHours}h",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Late Badge
                        if (log.isLate) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${TranslationHelper.get("late", isArabic)} (+${log.lateMinutes}m)",
                                    color = Color(0xFFEF4444),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = TranslationHelper.get("present", isArabic),
                                    color = Color(0xFF10B981),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Overtime Badge
                        if (log.isOvertime) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${TranslationHelper.get("overtime", isArabic)} +${log.overtimeMinutes}m",
                                    color = Color(0xFF10B981),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CameraQrScannerView(
    onQrCodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(executor, QrCodeAnalyzer { qrCodeValue ->
                onQrCodeScanned(qrCodeValue)
            })

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                Log.e("CameraQrScannerView", "Failed to bind CameraX use cases", e)
            }
        }, executor)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                val cameraProvider = ProcessCameraProvider.getInstance(context).get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                Log.e("CameraQrScannerView", "Failed to unbind CameraX on dispose", e)
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

class QrCodeAnalyzer(
    private val onQrCodeScanned: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()

    private val scanner = BarcodeScanning.getClient(options)

    private var isScanningActive = true

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (!isScanningActive) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue
                        if (rawValue != null) {
                            isScanningActive = false
                            onQrCodeScanned(rawValue)
                            break
                        }
                    }
                }
                .addOnFailureListener {
                    // Fail gracefully
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}

@Composable
fun GpsRadarPulseView(
    isInside: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RadarPulse")
    val pulseScale1 by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val pulseAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha1"
    )

    Box(
        modifier = modifier
            .size(54.dp)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        val pulseColor = if (isInside) Color(0xFF10B981) else Color(0xFFEF4444)
        
        // Pulsing Ring
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pulseScale1
                    scaleY = pulseScale1
                    alpha = pulseAlpha1
                }
                .background(pulseColor, shape = CircleShape)
        )
        
        // Center core
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(pulseColor.copy(alpha = 0.15f), shape = CircleShape)
                .border(2.dp, pulseColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isInside) Icons.Default.GpsFixed else Icons.Default.GpsOff,
                contentDescription = null,
                tint = pulseColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun GpsGeofenceVisualizer(
    officeLat: Double,
    officeLng: Double,
    userLat: Double,
    userLng: Double,
    geofenceRadiusMeters: Float,
    isInside: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    // We want to calculate the real distance in meters
    val distance = remember(userLat, userLng) {
        val result = FloatArray(1)
        android.location.Location.distanceBetween(officeLat, officeLng, userLat, userLng, result)
        result[0]
    }

    // Let's create an infinite transition for pulsing blue user dot
    val infiniteTransition = rememberInfiniteTransition(label = "userPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    // Map themes and color variables retrieved outside Canvas to avoid @Composable inside draw block
    val primaryColor = MaterialTheme.colorScheme.primary
    val radarBg = if (isSystemInDarkTheme()) {
        Color(0xFF1E293B) // slate 800
    } else {
        Color(0xFFF1F5F9) // slate 100
    }
    
    val gridColor = if (isSystemInDarkTheme()) {
        Color(0xFF334155).copy(alpha = 0.5f)
    } else {
        Color(0xFFCBD5E1).copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(radarBg)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val cx = canvasWidth / 2f
            val cy = canvasHeight / 2f

            // Draw clean cybernetic coordinate grids
            val gridSize = 40f
            // Vertical grid lines
            var x = 0f
            while (x < canvasWidth) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                    end = androidx.compose.ui.geometry.Offset(x, canvasHeight),
                    strokeWidth = 1f
                )
                x += gridSize
            }
            // Horizontal grid lines
            var y = 0f
            while (y < canvasHeight) {
                drawLine(
                    color = gridColor,
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(canvasWidth, y),
                    strokeWidth = 1f
                )
                y += gridSize
            }

            // Draw faint concentric rings for scale reference
            val ringCount = 3
            for (i in 1..ringCount) {
                drawCircle(
                    color = gridColor.copy(alpha = 0.3f),
                    radius = (canvasWidth / 2f) * (i.toFloat() / ringCount) * 0.9f,
                    center = androidx.compose.ui.geometry.Offset(cx, cy),
                    style = Stroke(
                        width = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                )
            }

            // Calculations for placing user position dynamically based on distance.
            val maxDisplayDistance = kotlin.math.max(geofenceRadiusMeters * 1.5f, distance)
            val drawingBoundaryRadius = (kotlin.math.min(cx, cy) * 0.75f)
            val metersToPixels = drawingBoundaryRadius / maxDisplayDistance

            // Visual geofence circle radius in pixels
            val geofenceRadiusPixels = geofenceRadiusMeters * metersToPixels

            // Shaded geofence circle
            val geofenceFillColor = if (isInside) {
                Color(0xFF10B981).copy(alpha = 0.08f) // Emerald
            } else {
                Color(0xFFEF4444).copy(alpha = 0.04f) // Red
            }
            val geofenceBorderColor = if (isInside) {
                Color(0xFF10B981).copy(alpha = 0.6f)
            } else {
                Color(0xFFEF4444).copy(alpha = 0.4f)
            }

            drawCircle(
                color = geofenceFillColor,
                radius = geofenceRadiusPixels,
                center = androidx.compose.ui.geometry.Offset(cx, cy)
            )

            drawCircle(
                color = geofenceBorderColor,
                radius = geofenceRadiusPixels,
                center = androidx.compose.ui.geometry.Offset(cx, cy),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                )
            )

            // Calculate user position offset
            val deltaLat = userLat - officeLat
            val deltaLng = userLng - officeLng
            val angle = kotlin.math.atan2(deltaLat, deltaLng)
            
            // User visual offset from center in pixels
            val userOffsetPixels = distance * metersToPixels
            val userX = cx + (kotlin.math.cos(angle) * userOffsetPixels).toFloat()
            val userY = cy - (kotlin.math.sin(angle) * userOffsetPixels).toFloat()

            // Draw line connecting Office to User
            val lineColor = if (isInside) Color(0xFF10B981).copy(alpha = 0.8f) else Color(0xFFEF4444).copy(alpha = 0.6f)
            drawLine(
                color = lineColor,
                start = androidx.compose.ui.geometry.Offset(cx, cy),
                end = androidx.compose.ui.geometry.Offset(userX, userY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = if (!isInside) PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) else null
            )

            // Draw Pulsing Circle around User Location
            drawCircle(
                color = Color(0xFF3B82F6).copy(alpha = pulseAlpha),
                radius = 12.dp.toPx() * pulseScale,
                center = androidx.compose.ui.geometry.Offset(userX, userY)
            )

            // Draw User Location Dot
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(userX, userY)
            )
            drawCircle(
                color = Color(0xFF3B82F6),
                radius = 5.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(userX, userY)
            )

            // Draw Office Pin Center Base
            drawCircle(
                color = Color(0xFF1E293B).copy(alpha = 0.2f),
                radius = 14.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(cx, cy)
            )
            drawCircle(
                color = primaryColor,
                radius = 8.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(cx, cy)
            )
        }

        // Left Top corner: Compass North & GPS status badge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "N",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), modifier = Modifier.height(10.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isArabic) "نطاق: ${geofenceRadiusMeters.toInt()}م" else "Range: ${geofenceRadiusMeters.toInt()}m",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Center overlay text label on the canvas
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val statusText = if (isInside) {
                    if (isArabic) "متصل بالنطاق المعتمد" else "Authorized Boundary Connected"
                } else {
                    if (isArabic) "خارج نطاق التغطية" else "Out of Authorized Bounds"
                }
                
                val statusColor = if (isInside) Color(0xFF10B981) else Color(0xFFEF4444)
                
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(statusColor, CircleShape)
                )
                
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            
            Text(
                text = if (isArabic) {
                    "المسافة الحالية: %.1f متر".format(distance)
                } else {
                    "Current Distance: %.1f m".format(distance)
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BeautifulQrCodeView(
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val qrColor = if (isDark) Color.White else Color.Black
    val qrBgColor = if (isDark) Color(0xFF1E293B) else Color.White
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(qrBgColor)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = size.width
            val matrixSize = 21
            val cellSize = canvasSize / matrixSize

            // 1. Generate grid
            val qrGrid = Array(matrixSize) { BooleanArray(matrixSize) }

            // Deterministic Random for general data cells
            val random = java.util.Random(text.hashCode().toLong())
            for (r in 0 until matrixSize) {
                for (c in 0 until matrixSize) {
                    qrGrid[r][c] = random.nextBoolean()
                }
            }

            // Helper to fill Finder Pattern
            fun fillFinder(rowOff: Int, colOff: Int) {
                for (r in 0..6) {
                    for (c in 0..6) {
                        val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                        val isCenter = r >= 2 && r <= 4 && c >= 2 && c <= 4
                        qrGrid[rowOff + r][colOff + c] = isBorder || isCenter
                    }
                }
            }

            // 2. Clear center logo area (rows 9..11, cols 9..11)
            for (r in 9..11) {
                for (c in 9..11) {
                    qrGrid[r][c] = false
                }
            }

            // 3. Clear areas around finders to add classic white quiet separators
            for (r in 0..7) {
                for (c in 0..7) {
                    if (r == 7 || c == 7) {
                        qrGrid[r][c] = false
                        if (c < matrixSize) qrGrid[r][matrixSize - 1 - c] = false
                        if (r < matrixSize) qrGrid[matrixSize - 1 - r][c] = false
                    }
                }
            }

            // 4. Fill finder patterns
            fillFinder(0, 0)                   // Top-Left
            fillFinder(0, matrixSize - 7)      // Top-Right
            fillFinder(matrixSize - 7, 0)      // Bottom-Left

            // 5. Drawing elements
            for (r in 0 until matrixSize) {
                for (c in 0 until matrixSize) {
                    if (qrGrid[r][c]) {
                        val x = c * cellSize
                        val y = r * cellSize

                        // Corner finders are styled with brand accent color, standard cells with standard QR color
                        val isInsideFinder = (r < 7 && c < 7) || 
                                             (r < 7 && c >= matrixSize - 7) || 
                                             (r >= matrixSize - 7 && c < 7)
                        val color = if (isInsideFinder) accentColor else qrColor

                        // Draw beautifully rounded dots or pixels
                        drawRoundRect(
                            color = color,
                            topLeft = androidx.compose.ui.geometry.Offset(x + 1f, y + 1f),
                            size = androidx.compose.ui.geometry.Size(cellSize - 2f, cellSize - 2f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellSize * 0.25f, cellSize * 0.25f)
                        )
                    }
                }
            }

            // Draw a tiny solid accent square in the center where the logo sits
            val logoSize = cellSize * 3
            val logoX = (canvasSize - logoSize) / 2f
            val logoY = (canvasSize - logoSize) / 2f
            drawRoundRect(
                color = accentColor,
                topLeft = androidx.compose.ui.geometry.Offset(logoX, logoY),
                size = androidx.compose.ui.geometry.Size(logoSize, logoSize),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellSize * 0.5f, cellSize * 0.5f)
            )
        }

        // Mini clean corporate letter overlay in center of the canvas!
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "N",
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
