package com.ternakrejeki.sirekos

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddHomeWork
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ternakrejeki.sirekos.data.AccessState
import com.ternakrejeki.sirekos.data.ApiException
import com.ternakrejeki.sirekos.data.KosFilter
import com.ternakrejeki.sirekos.data.KosItem
import com.ternakrejeki.sirekos.data.KosSort
import com.ternakrejeki.sirekos.data.OwnerFormState
import com.ternakrejeki.sirekos.data.SiRekosApi
import com.ternakrejeki.sirekos.data.UserInfo
import com.ternakrejeki.sirekos.ui.AccountScreen
import com.ternakrejeki.sirekos.ui.BrandBlue
import com.ternakrejeki.sirekos.ui.BrandBlueDark
import com.ternakrejeki.sirekos.ui.BrandBlueSoft
import com.ternakrejeki.sirekos.ui.DetailScreen
import com.ternakrejeki.sirekos.ui.ExploreScreen
import com.ternakrejeki.sirekos.ui.InkDark
import com.ternakrejeki.sirekos.ui.InkMuted
import com.ternakrejeki.sirekos.ui.OwnerScreen
import com.ternakrejeki.sirekos.ui.PaywallDialog
import com.ternakrejeki.sirekos.ui.RoleOnboardingDialog
import com.ternakrejeki.sirekos.ui.SiRekosTheme
import com.ternakrejeki.sirekos.ui.SurfaceBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val incomingAuthSid = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthIntent(intent)
        setContent {
            SiRekosTheme {
                SiRekosApp(
                    pendingAuthSid = incomingAuthSid.value,
                    onConsumeAuthSid = { incomingAuthSid.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "sirekos" && data.host == "auth") {
            val sid = data.getQueryParameter("sid")?.trim().orEmpty()
            if (sid.isNotBlank()) {
                incomingAuthSid.value = sid
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SiRekosApp(
    pendingAuthSid: String?,
    onConsumeAuthSid: () -> Unit
) {
    val context = LocalContext.current
    val api = remember { SiRekosApi(context.applicationContext) }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableIntStateOf(0) }
    var catalog by remember { mutableStateOf(api.loadCachedCatalog()) }
    var fromCache by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var access by remember { mutableStateOf(AccessState(deviceId = api.deviceId)) }
    var user by remember { mutableStateOf<UserInfo?>(null) }
    var isAdmin by remember { mutableStateOf(false) }
    var adminWa by remember { mutableStateOf("6288989669670") }
    var trialEndsAt by remember { mutableLongStateOf(0L) }
    var remainingSeconds by remember { mutableLongStateOf(120L) }

    var savedIds by remember { mutableStateOf(api.getSavedIds()) }
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(KosFilter.SEMUA) }
    var selectedCity by remember { mutableStateOf("") }
    var selectedDistrict by remember { mutableStateOf("") }
    var selectedSort by remember { mutableStateOf(KosSort.REKOMENDASI) }

    var activeDetail by remember { mutableStateOf<KosItem?>(null) }
    var showPaywall by remember { mutableStateOf(false) }
    var showRoleDialog by remember { mutableStateOf(false) }
    var paywallBusy by remember { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var ownerForm by remember { mutableStateOf(OwnerFormState()) }
    var ownerSubmitting by remember { mutableStateOf(false) }
    var qrisProofUri by remember { mutableStateOf<Uri?>(null) }

    fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    }

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            toast("Tidak ada aplikasi untuk membuka tautan ini.")
        }
    }

    fun openCustomTab(url: String) {
        val heightPx = (context.resources.displayMetrics.heightPixels * 0.72f).toInt().coerceAtLeast(600)
        fun buildIntent(pkg: String?): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (!pkg.isNullOrBlank()) setPackage(pkg)
            val extras = Bundle().apply {
                putBinder("android.support.customtabs.extra.SESSION", null)
                putInt("android.support.customtabs.extra.TOOLBAR_COLOR", AndroidColor.rgb(30, 85, 207))
                putBoolean("android.support.customtabs.extra.ENABLE_URLBAR_HIDING", true)
                putInt("androidx.browser.customtabs.extra.INITIAL_ACTIVITY_HEIGHT_PX", heightPx)
                putInt("androidx.browser.customtabs.extra.ACTIVITY_HEIGHT_RESIZE_BEHAVIOR", 1)
                putInt("androidx.browser.customtabs.extra.TOOLBAR_CORNER_RADIUS_DP", 18)
            }
            putExtras(extras)
        }
        val activity = context as? Activity
        try {
            val chromeIntent = buildIntent("com.android.chrome")
            if (activity != null) {
                @Suppress("DEPRECATION")
                activity.startActivityForResult(chromeIntent, 9001)
            } else {
                context.startActivity(chromeIntent)
            }
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(buildIntent(null))
            } catch (_: ActivityNotFoundException) {
                openExternalUrl(url)
            }
        }
    }

    fun openPaywallGuarded() {
        if (isAdmin || access.reason == "admin" || access.subscription != null) {
            showPaywall = true
            return
        }
        if (user == null) {
            currentTab = 3
            toast("Silakan masuk ke akun dulu untuk membuka akses Pro.")
            return
        }
        showPaywall = true
    }

    fun openWhatsApp(rawNumber: String, message: String) {
        val number = SiRekosApi.normalizeWa(rawNumber)
        if (number.length < 9) {
            toast("Nomor WhatsApp belum tersedia.")
            return
        }
        openExternalUrl("https://wa.me/$number?text=${SiRekosApi.encodeUrl(message)}")
    }

    fun applyAccess(next: AccessState) {
        access = next
        trialEndsAt = SystemClock.elapsedRealtime() + (next.trialRemaining.coerceAtLeast(0) * 1000L)
        remainingSeconds = next.trialRemaining.coerceAtLeast(0).toLong()
    }

    fun refreshCatalog(force: Boolean = false) {
        if (loading && !force) return
        scope.launch {
            loading = true
            errorMessage = null
            try {
                val res = api.fetchCatalog()
                catalog = res.items
                fromCache = false
                user = res.user
                isAdmin = res.isAdmin
                adminWa = res.adminWa
                applyAccess(res.access)
                if (!res.access.roleSelected && !res.isAdmin && res.access.subscription == null) {
                    showRoleDialog = true
                }
            } catch (e: Exception) {
                if (catalog.isNotEmpty()) {
                    fromCache = true
                } else {
                    errorMessage = e.message ?: "Gagal memuat data kos. Periksa koneksi internet."
                }
            } finally {
                loading = false
            }
        }
    }

    // Muat data saat pertama kali buka
    LaunchedEffect(Unit) {
        refreshCatalog()
    }

    // Tangkap sesi balik dari Chrome Custom Tab (sirekos://auth?sid=...)
    LaunchedEffect(pendingAuthSid) {
        val sid = pendingAuthSid
        if (!sid.isNullOrBlank()) {
            onConsumeAuthSid()
            scope.launch {
                api.saveSession(sid)
                val verified = api.verifySession(sid)
                if (verified != null) {
                    user = verified
                    toast("Berhasil masuk sebagai ${verified.nama}!")
                } else {
                    toast("Sesi diterima, menyinkronkan akun…")
                }
                refreshCatalog(force = true)
            }
        }
    }

    // Countdown 2 menit yang mengunci akses otomatis saat habis
    LaunchedEffect(trialEndsAt, access.trialStarted, access.subscription, isAdmin) {
        while (!isAdmin && access.subscription == null && access.trialStarted && trialEndsAt > 0L) {
            val left = ((trialEndsAt - SystemClock.elapsedRealtime() + 999L) / 1000L).coerceAtLeast(0L)
            remainingSeconds = left
            if (left <= 0L) {
                if (!access.locked) {
                    access = access.copy(locked = true, trialRemaining = 0, reason = "trial_expired")
                }
                break
            }
            delay(1000L)
        }
    }

    // Pemilih foto aman terhadap lifecycle OS
    val ownerPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            ownerForm = ownerForm.copy(photos = uris.take(6))
        }
    }

    val proofPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            qrisProofUri = uri
        }
    }

    // Tangani tombol Back HP dengan benar
    BackHandler(enabled = activeDetail != null || currentTab != 0) {
        when {
            activeDetail != null -> activeDetail = null
            currentTab != 0 -> currentTab = 0
        }
    }

    fun openKosDetail(item: KosItem) {
        scope.launch {
            try {
                val detail = api.fetchDetail(item.id)
                applyAccess(detail.access)
                activeDetail = detail.item
            } catch (e: ApiException) {
                if (e.statusCode == 402) {
                    e.payload?.optJSONObject("access")?.let { applyAccess(api.parseAccess(it)) }
                    openPaywallGuarded()
                } else {
                    toast(e.message)
                }
            } catch (e: Exception) {
                toast(e.message ?: "Gagal membuka detail kos.")
            }
        }
    }

    fun toggleSave(id: String) {
        val next = if (savedIds.contains(id)) savedIds - id else savedIds + id
        savedIds = next
        api.saveIds(next)
    }

    val detailItem = activeDetail
    if (detailItem != null) {
        DetailScreen(
            item = detailItem,
            isSaved = savedIds.contains(detailItem.id),
            onBack = { activeDetail = null },
            onToggleSave = { toggleSave(detailItem.id) },
            onOpenWa = { num ->
                scope.launch { api.track(detailItem.id, "wa_click") }
                openWhatsApp(
                    num,
                    "Halo, saya lihat ${detailItem.namaKos} di aplikasi SiRekos. Apakah kamar masih tersedia?"
                )
            },
            onOpenMaps = {
                scope.launch { api.track(detailItem.id, "maps_click") }
                val q = "${detailItem.lokasi} ${detailItem.kota}".trim()
                openExternalUrl("https://www.google.com/maps/search/?api=1&query=${SiRekosApi.encodeUrl(q)}")
            },
            onShare = {
                val shareText = "${detailItem.namaKos}\n${detailItem.hargaLabel}\n${detailItem.lokasi}\n${SiRekosApi.SITE}/sirekos/#${detailItem.id}"
                val intent = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, shareText)
                context.startActivity(Intent.createChooser(intent, "Bagikan info kos"))
            },
            onOpenUrl = { openExternalUrl(it) }
        )
    } else {
        Scaffold(
            containerColor = SurfaceBg,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "SiRekos",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            color = InkDark
                        )
                    },
                    actions = {
                        val badge = when {
                            isAdmin || access.reason == "admin" -> "★ Admin"
                            access.subscription != null -> "Pro Aktif"
                            access.role == "pemilik" -> "Sewain Kos"
                            access.trialStarted && remainingSeconds > 0L -> String.format(
                                Locale.US,
                                "%d:%02d",
                                remainingSeconds / 60,
                                remainingSeconds % 60
                            )
                            else -> "Pro"
                        }
                        Surface(
                            onClick = { openPaywallGuarded() },
                            shape = RoundedCornerShape(999.dp),
                            color = BrandBlueSoft,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = badge,
                                color = BrandBlueDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                    val navItems = listOf(
                        Triple(0, "Cari Kos", Icons.Default.Search),
                        Triple(1, "Tersimpan", Icons.Default.Bookmark),
                        Triple(2, "Sewain Kos", Icons.Default.AddHomeWork),
                        Triple(3, "Akun", Icons.Default.Person)
                    )
                    navItems.forEach { (idx, label, icon) ->
                        NavigationBarItem(
                            selected = currentTab == idx,
                            onClick = { currentTab = idx },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandBlue,
                                selectedTextColor = BrandBlue,
                                indicatorColor = BrandBlueSoft,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (currentTab) {
                    0, 1 -> ExploreScreen(
                        items = catalog,
                        savedIds = savedIds,
                        savedOnly = currentTab == 1,
                        loading = loading,
                        errorMessage = errorMessage,
                        fromCache = fromCache,
                        query = query,
                        onQueryChange = { query = it },
                        selectedFilter = selectedFilter,
                        onFilterChange = { selectedFilter = it },
                        selectedCity = selectedCity,
                        onCityChange = { selectedCity = it },
                        selectedDistrict = selectedDistrict,
                        onDistrictChange = { selectedDistrict = it },
                        selectedSort = selectedSort,
                        onSortChange = { selectedSort = it },
                        access = access,
                        isAdmin = isAdmin,
                        remainingSeconds = remainingSeconds,
                        onRefresh = { refreshCatalog() },
                        onOpenDetail = { openKosDetail(it) },
                        onToggleSave = { toggleSave(it) },
                        onOpenPaywall = { openPaywallGuarded() }
                    )

                    2 -> OwnerScreen(
                        form = ownerForm,
                        submitting = ownerSubmitting,
                        onFormChange = { ownerForm = it },
                        onPickPhotos = { ownerPhotoPicker.launch("image/*") },
                        onSubmit = {
                            if (ownerForm.namaKos.trim().length < 3 ||
                                ownerForm.lokasi.trim().length < 4 ||
                                ownerForm.wa.trim().isBlank()
                            ) {
                                toast("Lengkapi nama kos, alamat lengkap, dan nomor WhatsApp pemilik.")
                                return@OwnerScreen
                            }
                            scope.launch {
                                ownerSubmitting = true
                                try {
                                    val msg = api.submitKos(ownerForm)
                                    ownerForm = OwnerFormState()
                                    toast(msg)
                                    refreshCatalog()
                                } catch (e: Exception) {
                                    toast(e.message ?: "Gagal mengirim data kos.")
                                } finally {
                                    ownerSubmitting = false
                                }
                            }
                        },
                        onRegisterViaWa = {
                            openWhatsApp(adminWa, "Halo Admin SiRekos, saya ingin mendaftarkan kamar kos saya.")
                        }
                    )

                    3 -> AccountScreen(
                        user = user,
                        isAdmin = isAdmin,
                        access = access,
                        authLoading = authLoading,
                        onLoginWa = { wa, pw ->
                            if (wa.isBlank() || pw.isBlank()) {
                                toast("Isi nomor WhatsApp dan kata sandi.")
                                return@AccountScreen
                            }
                            scope.launch {
                                authLoading = true
                                try {
                                    user = api.loginWa(wa.trim(), pw)
                                    toast("Berhasil masuk!")
                                    refreshCatalog()
                                } catch (e: Exception) {
                                    toast(e.message ?: "Login gagal.")
                                } finally {
                                    authLoading = false
                                }
                            }
                        },
                        onLogout = {
                            scope.launch {
                                api.logout()
                                user = null
                                isAdmin = false
                                toast("Anda telah keluar.")
                                refreshCatalog()
                            }
                        },
                        onGoogleAuth = {
                            openCustomTab("${SiRekosApi.SITE}/sirekos/api.php?a=app_auth")
                        },
                        onOpenWebDashboard = { openExternalUrl("${SiRekosApi.SITE}/dashboard") },
                        onOpenPaywall = { openPaywallGuarded() },
                        onOpenRolePicker = { showRoleDialog = true },
                        onContactAdmin = {
                            openWhatsApp(adminWa, "Halo Admin SiRekos, saya butuh bantuan.")
                        }
                    )
                }
            }
        }
    }

    if (showRoleDialog) {
        RoleOnboardingDialog(
            onSelectRole = { role ->
                showRoleDialog = false
                scope.launch {
                    try {
                        val next = api.setRole(role)
                        applyAccess(next)
                        currentTab = if (role == "pemilik") 2 else 0
                        refreshCatalog()
                    } catch (e: Exception) {
                        toast(e.message ?: "Gagal menyimpan peran.")
                    }
                }
            },
            onDismiss = { showRoleDialog = false }
        )
    }

    if (showPaywall) {
        PaywallDialog(
            access = access,
            user = user,
            isAdmin = isAdmin,
            busy = paywallBusy,
            qrisProofUri = qrisProofUri,
            onPickProof = { proofPhotoPicker.launch("image/*") },
            onSaveQris = { url ->
                scope.launch {
                    val ok = api.saveImageToGallery(url, "QRIS_SiRekos_5000.jpg")
                    toast(if (ok) "QRIS disimpan ke Galeri (Pictures/SiRekos)." else "Gagal menyimpan gambar QRIS.")
                }
            },
            onSubmitQris = { name, wa, proof ->
                if (name.trim().length < 2 || wa.trim().isBlank()) {
                    toast("Isi nama dan nomor WhatsApp Anda.")
                    return@PaywallDialog
                }
                scope.launch {
                    paywallBusy = true
                    try {
                        val (msg, next) = api.subscribeQris(name.trim(), wa.trim(), proof)
                        applyAccess(next)
                        qrisProofUri = null
                        toast(msg)
                        showPaywall = false
                        refreshCatalog()
                    } catch (e: Exception) {
                        toast(e.message ?: "Gagal mengirim konfirmasi QRIS.")
                    } finally {
                        paywallBusy = false
                    }
                }
            },
            onPaySaldo = {
                scope.launch {
                    paywallBusy = true
                    try {
                        val (msg, next) = api.subscribeSaldo()
                        applyAccess(next)
                        toast(msg)
                        showPaywall = false
                        refreshCatalog()
                    } catch (e: Exception) {
                        toast(e.message ?: "Pembayaran saldo gagal.")
                    } finally {
                        paywallBusy = false
                    }
                }
            },
            onRedeemCode = { code ->
                if (code.trim().isBlank()) {
                    toast("Masukkan kode akses atau nomor WhatsApp.")
                    return@PaywallDialog
                }
                scope.launch {
                    paywallBusy = true
                    try {
                        val (msg, next) = api.redeemCode(code.trim())
                        applyAccess(next)
                        toast(msg)
                        showPaywall = false
                        refreshCatalog()
                    } catch (e: Exception) {
                        toast(e.message ?: "Kode akses tidak ditemukan.")
                    } finally {
                        paywallBusy = false
                    }
                }
            },
            onConfirmPendingWa = { code ->
                openWhatsApp(adminWa, "Halo Admin SiRekos, mohon cek konfirmasi transfer QRIS saya dengan kode $code.")
            },
            onDismiss = { showPaywall = false }
        )
    }
}
