package com.ternakrejeki.sirekos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ternakrejeki.sirekos.data.DEFAULT_FACILITIES
import com.ternakrejeki.sirekos.data.OwnerFormState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerScreen(
    form: OwnerFormState,
    submitting: Boolean,
    onFormChange: (OwnerFormState) -> Unit,
    onPickPhotos: () -> Unit,
    onSubmit: () -> Unit,
    onRegisterViaWa: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Sewain Kos",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = InkDark
        )
        Text(
            text = "Pasang kamar kos harian, mingguan, atau bulanan agar cepat ditemukan penyewa.",
            fontSize = 13.sp,
            color = InkMuted
        )

        // Kartu Daftar Cepat via WhatsApp
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Daftar Cepat Lewat WhatsApp", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkDark)
                Text(
                    text = "Mau dibantu input langsung oleh tim admin? Kirim foto dan detail kamar lewat WhatsApp.",
                    fontSize = 13.sp,
                    color = InkMuted
                )
                Button(
                    onClick = onRegisterViaWa,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hubungi Admin via WhatsApp", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Form Pendaftaran Mandiri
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
                Text("Atau Isi Form Kamar Mandiri", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = InkDark)

                FormInput("Nama Kos *", form.namaKos) { onFormChange(form.copy(namaKos = it)) }
                FormInput("Nama Pengelola / Pemilik", form.pengirim) { onFormChange(form.copy(pengirim = it)) }
                FormInput("Nomor WhatsApp Pemilik *", form.wa, KeyboardType.Phone) { onFormChange(form.copy(wa = it)) }
                FormInput("Kota (mis. Malang, Surabaya, Jakarta)", form.kota) { onFormChange(form.copy(kota = it)) }
                FormInput("Kecamatan / Area", form.kecamatan) { onFormChange(form.copy(kecamatan = it)) }
                FormInput("Alamat Lengkap *", form.lokasi) { onFormChange(form.copy(lokasi = it)) }

                Text("Tipe Penghuni", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("campur" to "Campur", "putra" to "Putra", "putri" to "Putri").forEach { (key, label) ->
                        FilterChip(
                            selected = form.tipePenghuni == key,
                            onClick = { onFormChange(form.copy(tipePenghuni = key)) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                FormInput("Jumlah Kamar Tersedia", form.kamarTersedia, KeyboardType.Number) {
                    onFormChange(form.copy(kamarTersedia = it))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormInput("Harian (Rp)", form.hargaHarian, KeyboardType.Number, Modifier.weight(1f)) {
                        onFormChange(form.copy(hargaHarian = it))
                    }
                    FormInput("Mingguan (Rp)", form.hargaMingguan, KeyboardType.Number, Modifier.weight(1f)) {
                        onFormChange(form.copy(hargaMingguan = it))
                    }
                }
                FormInput("Bulanan (Rp)", form.hargaBulanan, KeyboardType.Number) {
                    onFormChange(form.copy(hargaBulanan = it))
                }

                Text("Fasilitas", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = InkDark)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DEFAULT_FACILITIES.forEach { f ->
                        val active = form.fasilitas.contains(f)
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) form.fasilitas - f else form.fasilitas + f
                                onFormChange(form.copy(fasilitas = next))
                            },
                            label = { Text(f, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = form.deskripsi,
                    onValueChange = { onFormChange(form.copy(deskripsi = it)) },
                    label = { Text("Deskripsi / Catatan Tambahan") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedButton(
                    onClick = onPickPhotos,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (form.photos.isEmpty()) "Pilih Hingga 6 Foto Kamar" else "${form.photos.size} Foto Dipilih (Ketuk untuk Ubah)",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onSubmit,
                    enabled = !submitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    if (submitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Mengirim Data Kos…")
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Kirim Data Kos", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun FormInput(
    label: String,
    value: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 13.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}
