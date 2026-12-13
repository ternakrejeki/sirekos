package com.ternakrejeki.sirekos.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ternakrejeki.sirekos.data.AccessState
import com.ternakrejeki.sirekos.data.SiRekosApi
import com.ternakrejeki.sirekos.data.UserInfo

@Composable
fun AccountScreen(
    user: UserInfo?,
    isAdmin: Boolean,
    access: AccessState,
    authLoading: Boolean,
    onLoginWa: (String, String) -> Unit,
    onLogout: () -> Unit,
    onGoogleAuth: () -> Unit,
    onOpenWebDashboard: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenRolePicker: () -> Unit,
    onContactAdmin: () -> Unit
) {
    var wa by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Akun TernakRejeki", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = InkDark)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (user == null) {
                    Button(
                        onClick = onGoogleAuth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Daftar Pakai Google", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Atau masuk dengan WhatsApp", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = InkMuted)
                    OutlinedTextField(
                        value = wa,
                        onValueChange = { wa = it },
                        label = { Text("Nomor WhatsApp") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pw,
                        onValueChange = { pw = it },
                        label = { Text("Kata Sandi") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onLoginWa(wa, pw) },
                        enabled = !authLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandBlue)
                    ) {
                        if (authLoading) {
                            CircularProgressIndicator(color = BrandBlue, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Masuk", fontWeight = FontWeight.Bold, color = BrandBlue)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(user.nama, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = InkDark)
                            if (user.wa.isNotBlank()) Text(user.wa, fontSize = 13.sp, color = InkMuted)
                            Text(
                                text = "Saldo: ${SiRekosApi.formatRupiah(user.saldo)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = BrandBlue
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenWebDashboard,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text("Top Up Saldo", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keluar")
                        }
                    }
                }
            }
        }

        // Kartu Akses & Peran
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Akses & Peran SiRekos", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkDark)
                val roleLabel = if (access.role == "pemilik") "Sewain Kos" else "Cari Kos"
                val statusLabel = when {
                    isAdmin || access.reason == "admin" -> "★ Admin (Akses Penuh)"
                    access.subscription != null -> "Aktif sampai ${access.subscription.aktifSampai}"
                    access.pendingOrder != null -> "Menunggu ACC QRIS (${access.pendingOrder.kodeAkses})"
                    else -> "Peran aktif: $roleLabel"
                }
                Text(statusLabel, fontSize = 13.sp, color = BrandBlueDark, fontWeight = FontWeight.SemiBold)

                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Aktifkan Pro", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onOpenRolePicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ganti Peran ($roleLabel)", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onContactAdmin,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hubungi Admin SiRekos", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun RoleOnboardingDialog(
    onSelectRole: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Peran di SiRekos", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pilih kebutuhan Anda supaya tampilan & akses langsung sesuai:",
                    fontSize = 13.sp,
                    color = InkMuted
                )
                Button(
                    onClick = { onSelectRole("penyewa") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    Text("Cari Kos (Gratis Coba 2 Menit)", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onSelectRole("pemilik") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrandBlue)
                ) {
                    Text("Sewain Kos (Pasang Kamar Kos)", fontWeight = FontWeight.Bold, color = BrandBlue)
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun PaywallDialog(
    access: AccessState,
    user: UserInfo?,
    isAdmin: Boolean,
    busy: Boolean,
    qrisProofUri: Uri?,
    onPickProof: () -> Unit,
    onSaveQris: (String) -> Unit,
    onSubmitQris: (String, String, Uri?) -> Unit,
    onPaySaldo: () -> Unit,
    onRedeemCode: (String) -> Unit,
    onConfirmPendingWa: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var payerName by remember { mutableStateOf(user?.nama.orEmpty()) }
    var payerWa by remember { mutableStateOf(user?.wa.orEmpty()) }
    var redeemText by remember { mutableStateOf("") }
    val qrisUrl = SiRekosApi.imageUrl(access.qrisImage)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Akses Pro SiRekos", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAdmin || access.reason == "admin") {
                    Text("★ Admin — Akses penuh aktif otomatis.", color = BrandBlue, fontWeight = FontWeight.Bold)
                } else if (user == null) {
                    Text(
                        "Silakan masuk ke akun Anda terlebih dahulu sebelum melanjutkan aktivasi Pro.",
                        fontSize = 13.sp,
                        color = InkMuted
                    )
                } else if (access.subscription != null) {
                    Surface(shape = RoundedCornerShape(12.dp), color = SuccessSoft, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Akses Pro Aktif", color = SuccessGreen, fontWeight = FontWeight.Bold)
                            Text("Kode akses: ${access.subscription.kodeAkses}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = InkDark)
                        }
                    }
                } else {
                    if (access.pendingOrder != null) {
                        Surface(shape = RoundedCornerShape(12.dp), color = WarningSoft, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Konfirmasi QRIS menunggu ACC (${access.pendingOrder.kodeAkses})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WarningAmber
                                )
                                OutlinedButton(
                                    onClick = { onConfirmPendingWa(access.pendingOrder.kodeAkses) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Follow Up via WhatsApp Admin", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("QRIS", fontSize = 12.sp) })
                        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Saldo TR", fontSize = 12.sp) })
                        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Kode", fontSize = 12.sp) })
                    }

                    when (selectedTab) {
                        0 -> {
                            AsyncImage(
                                model = qrisUrl,
                                contentDescription = "QRIS SiRekos Rp5.000",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                            )
                            OutlinedButton(
                                onClick = { onSaveQris(qrisUrl) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan QRIS ke Galeri", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            OutlinedTextField(
                                value = payerName,
                                onValueChange = { payerName = it },
                                label = { Text("Nama Anda") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = payerWa,
                                onValueChange = { payerWa = it },
                                label = { Text("Nomor WhatsApp") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = onPickProof,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (qrisProofUri == null) "Pilih Bukti Transfer" else "Bukti Transfer Dipilih ✓",
                                    fontSize = 13.sp
                                )
                            }
                            Button(
                                onClick = { onSubmitQris(payerName, payerWa, qrisProofUri) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Text(if (busy) "Mengirim…" else "Kirim Konfirmasi QRIS")
                            }
                        }

                        1 -> {
                            if (user == null) {
                                Text("Silakan masuk akun TernakRejeki di tab Akun untuk membayar instan memakai Saldo.", fontSize = 13.sp, color = InkMuted)
                            } else {
                                Text("Saldo Anda: ${SiRekosApi.formatRupiah(user.saldo)}", fontWeight = FontWeight.Bold, color = BrandBlue)
                                Text("Potong Rp5.000 langsung dari saldo untuk mengaktifkan akses Pro instan.", fontSize = 13.sp, color = InkMuted)
                                Button(
                                    onClick = onPaySaldo,
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Text(if (busy) "Memproses…" else "Bayar Rp5.000 dari Saldo")
                                }
                            }
                        }

                        2 -> {
                            Text("Sudah pernah bayar? Masukkan kode akses (SRK-XXXXXX) atau nomor WhatsApp Anda.", fontSize = 13.sp, color = InkMuted)
                            OutlinedTextField(
                                value = redeemText,
                                onValueChange = { redeemText = it },
                                label = { Text("Kode Akses / No. WhatsApp") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onRedeemCode(redeemText) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Text(if (busy) "Memeriksa…" else "Pulihkan Akses")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
