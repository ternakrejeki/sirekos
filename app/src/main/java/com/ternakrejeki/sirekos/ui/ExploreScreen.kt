package com.ternakrejeki.sirekos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ternakrejeki.sirekos.data.AccessState
import com.ternakrejeki.sirekos.data.KosFilter
import com.ternakrejeki.sirekos.data.KosItem
import com.ternakrejeki.sirekos.data.KosSort
import com.ternakrejeki.sirekos.data.SiRekosApi
import java.util.Locale

@Composable
fun ExploreScreen(
    items: List<KosItem>,
    savedIds: Set<String>,
    savedOnly: Boolean,
    loading: Boolean,
    errorMessage: String?,
    fromCache: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: KosFilter,
    onFilterChange: (KosFilter) -> Unit,
    selectedCity: String,
    onCityChange: (String) -> Unit,
    selectedDistrict: String,
    onDistrictChange: (String) -> Unit,
    selectedSort: KosSort,
    onSortChange: (KosSort) -> Unit,
    access: AccessState,
    isAdmin: Boolean,
    remainingSeconds: Long,
    onRefresh: () -> Unit,
    onOpenDetail: (KosItem) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenPaywall: () -> Unit
) {
    var showFilterDialog by remember { mutableStateOf(false) }

    val isLocked = !isAdmin &&
        access.subscription == null &&
        access.role == "penyewa" &&
        (access.locked || (access.trialStarted && remainingSeconds <= 0L))

    val cities = remember(items) {
        listOf("Semua Kota") + items.map { it.kota }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val districts = remember(items, selectedCity) {
        val base = if (selectedCity.isBlank()) items else items.filter { it.kota == selectedCity }
        listOf("Semua Area") + base.map { it.kecamatan }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filtered = remember(items, savedIds, savedOnly, query, selectedFilter, selectedCity, selectedDistrict, selectedSort) {
        val q = query.trim().lowercase(Locale.ROOT)
        val base = items.filter { item ->
            if (savedOnly && !savedIds.contains(item.id)) return@filter false
            if (savedOnly) return@filter true
            if (q.isNotEmpty()) {
                val hay = "${item.namaKos} ${item.kota} ${item.kecamatan} ${item.lokasi} ${item.fasilitas.joinToString(" ")} ${item.hargaLabel}"
                    .lowercase(Locale.ROOT)
                if (!hay.contains(q)) return@filter false
            }
            if (selectedCity.isNotBlank() && item.kota != selectedCity) return@filter false
            if (selectedDistrict.isNotBlank() && item.kecamatan != selectedDistrict) return@filter false
            when (selectedFilter) {
                KosFilter.SEMUA -> true
                KosFilter.ADA_FOTO -> item.foto.isNotEmpty()
                KosFilter.ADA_WA -> item.waCount > 0 || item.wa.isNotEmpty()
                KosFilter.HARIAN -> item.hargaHarian > 0L || item.siklus.contains("harian")
                KosFilter.MINGGUAN -> item.hargaMingguan > 0L || item.siklus.contains("mingguan")
                KosFilter.BULANAN -> item.hargaBulanan > 0L || item.siklus.contains("bulanan")
                KosFilter.PUTRA -> item.tipePenghuni.equals("putra", true)
                KosFilter.PUTRI -> item.tipePenghuni.equals("putri", true)
                KosFilter.CAMPUR -> item.tipePenghuni.equals("campur", true)
                KosFilter.HEMAT -> (item.hargaHarian in 1L..50000L) || (item.hargaBulanan in 1L..600000L)
            }
        }
        if (savedOnly) base else when (selectedSort) {
            KosSort.REKOMENDASI -> base
            KosSort.TERMURAH -> base.sortedBy { it.minPrice }
            KosSort.TERPOPULER -> base.sortedByDescending { it.popularityScore }
            KosSort.TERBARU -> base.sortedByDescending { it.dibuatPada }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!savedOnly) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cari Kos di Indonesia",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark
                    )
                    Text(
                        text = "Harian, mingguan, dan bulanan — langsung hubungi pemilik.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )

                    // Banner trial / paywall untuk peran Cari Kos
                    if (!isAdmin && access.subscription == null && access.role == "penyewa") {
                        TrialBanner(
                            locked = access.locked || (access.trialStarted && remainingSeconds <= 0L),
                            trialStarted = access.trialStarted,
                            remainingSeconds = remainingSeconds,
                            onOpenPaywall = onOpenPaywall
                        )
                    }

                    // Kotak pencarian
                    OutlinedTextField(
                        value = if (isLocked) "" else query,
                        onValueChange = { if (isLocked) onOpenPaywall() else onQueryChange(it) },
                        enabled = !isLocked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isLocked) { onOpenPaywall() },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(
                                if (isLocked) "Pencarian terkunci — aktifkan Pro" else "Cari nama kos, kota, area, atau fasilitas…",
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = { Icon(if (isLocked) Icons.Default.Lock else Icons.Default.Search, contentDescription = null, tint = if (isLocked) InkMuted else BrandBlue) },
                        trailingIcon = {
                            if (!isLocked && query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            disabledContainerColor = Color(0xFFF1F5F9),
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = CardBorder,
                            disabledBorderColor = CardBorder
                        )
                    )

                    // Baris tombol Filter Kota/Urutan + Refresh
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeFilterCount = (if (selectedCity.isNotBlank()) 1 else 0) +
                            (if (selectedDistrict.isNotBlank()) 1 else 0) +
                            (if (selectedSort != KosSort.REKOMENDASI) 1 else 0)
                        OutlinedButton(
                            onClick = { if (isLocked) onOpenPaywall() else showFilterDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                        ) {
                            Icon(if (isLocked) Icons.Default.Lock else Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isLocked) "Filter Terkunci" else if (activeFilterCount > 0) "Kota & Urutan ($activeFilterCount)" else "Kota & Urutan",
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Muat ulang", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Chip filter cepat horizontal
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KosFilter.entries.forEach { f ->
                            val selected = !isLocked && selectedFilter == f
                            FilterChip(
                                selected = selected,
                                onClick = { if (isLocked) onOpenPaywall() else onFilterChange(f) },
                                label = { Text(f.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White,
                                    labelColor = if (isLocked) InkMuted else InkDark
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CardBorder
                                )
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Kos Tersimpan",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkDark
                    )
                    Text(
                        text = "${filtered.size} kos favorit tersimpan di perangkat ini.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                }
            }
        }

        if (fromCache) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarningSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Menampilkan data tersimpan (offline). Tekan muat ulang saat internet aktif.",
                        fontSize = 12.sp,
                        color = WarningAmber,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEE2E2),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        fontSize = 13.sp,
                        color = DangerRed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (isLocked) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Masa Coba Gratis 2 Menit Selesai",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = InkDark
                        )
                        Text(
                            text = "Daftar kos, foto, lokasi, pencarian, dan filter dikunci sementara. Masuk akun dan aktifkan Pro untuk membuka semua akses.",
                            fontSize = 13.sp,
                            color = InkMuted
                        )
                        Button(
                            onClick = onOpenPaywall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Text("Aktifkan Pro", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (loading && items.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BrandBlue)
                        Spacer(Modifier.height(10.dp))
                        Text("Memuat daftar kos…", color = InkMuted, fontSize = 13.sp)
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.HomeWork, contentDescription = null, tint = InkMuted, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (savedOnly) "Belum ada kos tersimpan." else "Kos yang cocok belum ditemukan.",
                            fontWeight = FontWeight.SemiBold,
                            color = InkDark
                        )
                        if (!savedOnly && (query.isNotEmpty() || selectedFilter != KosFilter.SEMUA || selectedCity.isNotBlank() || selectedDistrict.isNotBlank())) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = {
                                onQueryChange("")
                                onFilterChange(KosFilter.SEMUA)
                                onCityChange("")
                                onDistrictChange("")
                            }) {
                                Text("Reset semua filter")
                            }
                        }
                    }
                }
            }
        } else {
            if (!savedOnly) {
                item {
                    Text(
                        text = "Menampilkan ${filtered.size} kos • Urutan: ${selectedSort.label}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMuted
                    )
                }
            }
            items(filtered, key = { it.id }) { item ->
                KosListingCard(
                    item = item,
                    isSaved = savedIds.contains(item.id),
                    onClick = { onOpenDetail(item) },
                    onToggleSave = { onToggleSave(item.id) }
                )
            }
        }
    }

    if (showFilterDialog) {
        FilterLocationDialog(
            cities = cities,
            selectedCity = selectedCity.ifBlank { "Semua Kota" },
            districts = districts,
            selectedDistrict = selectedDistrict.ifBlank { "Semua Area" },
            selectedSort = selectedSort,
            onDismiss = { showFilterDialog = false },
            onApply = { c, d, s ->
                onCityChange(if (c == "Semua Kota") "" else c)
                onDistrictChange(if (d == "Semua Area") "" else d)
                onSortChange(s)
                showFilterDialog = false
            }
        )
    }
}

@Composable
private fun TrialBanner(
    locked: Boolean,
    trialStarted: Boolean,
    remainingSeconds: Long,
    onOpenPaywall: () -> Unit
) {
    val bg = if (locked) Color(0xFFFFF1F2) else BrandBlueSoft
    val fg = if (locked) DangerRed else BrandBlueDark
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, if (locked) Color(0xFFFECDD3) else CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPaywall)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = when {
                            locked -> "Masa coba 2 menit selesai"
                            trialStarted -> String.format(
                                Locale.US,
                                "Sisa coba gratis %d:%02d",
                                remainingSeconds / 60,
                                remainingSeconds % 60
                            )
                            else -> "Gratis coba 2 menit pertama"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = fg
                    )
                    Text(
                        text = "Aktifkan Pro untuk akses penuh",
                        fontSize = 12.sp,
                        color = InkMuted
                    )
                }
            }
            Button(
                onClick = onOpenPaywall,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) {
                Text("Pro", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun KosListingCard(
    item: KosItem,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            val cover = item.foto.firstOrNull()?.let { SiRekosApi.imageUrl(it) }.orEmpty()
            if (cover.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .background(SurfaceBg)
                ) {
                    AsyncImage(
                        model = cover,
                        contentDescription = item.namaKos,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.foto.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${item.foto.size} foto",
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandBlueSoft
                    ) {
                        Text(
                            text = item.tipePenghuni.replaceFirstChar { it.uppercase() },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlueDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (item.terverifikasi) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessSoft
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Terverifikasi",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }

                Text(
                    text = item.namaKos,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.hargaLabel.ifBlank { "Hubungi pemilik" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlue
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = InkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = item.locationShort,
                        fontSize = 13.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.fasilitas.isNotEmpty()) {
                    Text(
                        text = item.fasilitas.take(4).joinToString(" • "),
                        fontSize = 12.sp,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Text("Lihat Detail", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onToggleSave,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isSaved) BrandBlue else CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSaved) BrandBlueSoft else Color.White,
                            contentColor = BrandBlue
                        )
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isSaved) "Tersimpan" else "Simpan",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterLocationDialog(
    cities: List<String>,
    selectedCity: String,
    districts: List<String>,
    selectedDistrict: String,
    selectedSort: KosSort,
    onDismiss: () -> Unit,
    onApply: (String, String, KosSort) -> Unit
) {
    var city by remember { mutableStateOf(selectedCity) }
    var district by remember { mutableStateOf(selectedDistrict) }
    var sort by remember { mutableStateOf(selectedSort) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Kota, Area & Urutan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Kota", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cities.forEach { c ->
                        FilterChip(
                            selected = city == c,
                            onClick = {
                                city = c
                                district = "Semua Area"
                            },
                            label = { Text(c, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Area / Kecamatan", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    districts.forEach { d ->
                        FilterChip(
                            selected = district == d,
                            onClick = { district = d },
                            label = { Text(d, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Urutkan", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KosSort.entries.forEach { s ->
                        FilterChip(
                            selected = sort == s,
                            onClick = { sort = s },
                            label = { Text(s.label, fontSize = 12.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(city, district, sort) }) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
