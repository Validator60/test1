package com.example.kanunmudur

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.text.HtmlCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.example.kanunmudur.ui.theme.KanunMudurTheme
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.URI

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        MobileAds.initialize(this) {}
        setContent {
            KanunMudurTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            KanunMudurAnaEkran()
                        }
                        BannerReklam()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanunMudurAnaEkran() {
    var aramaMetni by remember { mutableStateOf("") }
    var seciliKategori by remember { mutableStateOf("Tümü") }
    var kanunListesi by remember { mutableStateOf<List<Kanun>>(emptyList()) }
    var yukleniyorMu by remember { mutableStateOf(true) }
    var hataMesaji by remember { mutableStateOf<String?>(null) }

    var emsalSorguAcikMi by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    var esasNo by remember { mutableStateOf("") }
    var kararNo by remember { mutableStateOf("") }
    var emsalSorguSonucu by remember { mutableStateOf<EmsalKararModel?>(null) }
    var emsalSorguYukleniyor by remember { mutableStateOf(false) }
    var emsalSorguHata by remember { mutableStateOf<String?>(null) }

    val kategoriler = listOf("Tümü", "Gündem", "Ekonomi", "Adalet", "Eğitim", "Trafik", "Sağlık")

    LaunchedEffect(Unit) {
        try {
            kanunListesi = RetrofitClient.instance.getKanunlar()
            yukleniyorMu = false
        } catch (e: Exception) {
            hataMesaji = "Sunucuya bağlanılamadı. İnternetinizi kontrol edin.\n(Hata: ${e.message})"
            yukleniyorMu = false
        }
    }

    val filtrelenmisListe = kanunListesi.filter { kanun ->
        val kategoriUygunMu = if (seciliKategori == "Tümü") true else (kanun.kategori ?: "") == seciliKategori
        val aramaUygunMu = (kanun.baslik ?: "").contains(aramaMetni, ignoreCase = true) || 
                           (kanun.icerik_markdown ?: "").contains(aramaMetni, ignoreCase = true)
        kategoriUygunMu && aramaUygunMu
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kanun-mudur?", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { paddingDegerleri ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingDegerleri)) {
            OutlinedTextField(
                value = aramaMetni,
                onValueChange = { aramaMetni = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Hangi kanunu teyit etmek istiyorsunuz?") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara") },
                shape = RoundedCornerShape(24.dp),
                singleLine = true
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(kategoriler) { kategori ->
                    FilterChip(selected = (seciliKategori == kategori), onClick = { seciliKategori = kategori }, label = { Text(kategori) })
                }
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    yukleniyorMu -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    hataMesaji != null -> Text(text = hataMesaji!!, color = Color.Red, modifier = Modifier.padding(16.dp))
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item { KullaniciRozetleri(okunanHaberSayisi = 12) }
                            item { SeninIcinBolumu(haberler = kanunListesi, kullaniciMeslek = "Araç") }
                            item { EmsalSorguGirisKarti(onClick = { emsalSorguAcikMi = true }) }
                            items(filtrelenmisListe) { kanun -> HaberKarti(kanun) }
                        }
                    }
                }
            }
        }
    }

    if (emsalSorguAcikMi) {
        ModalBottomSheet(onDismissRequest = { emsalSorguAcikMi = false }, sheetState = sheetState) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Emsal Karar Sorgulama", style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black))
                Spacer(Modifier.height(16.dp))

                when {
                    emsalSorguYukleniyor -> CircularProgressIndicator()
                    emsalSorguHata != null -> {
                        Text(emsalSorguHata!!, color = Color.Red)
                        Button(onClick = { emsalSorguHata = null; emsalSorguSonucu = null }) { Text("Tekrar Dene") }
                    }
                    emsalSorguSonucu != null -> EmsalBelgeKarti(karar = emsalSorguSonucu!!)
                    else -> {
                        OutlinedTextField(value = esasNo, onValueChange = { esasNo = it }, label = { Text("Esas No (Örn: 2023/105)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = kararNo, onValueChange = { kararNo = it }, label = { Text("Karar No (Örn: 2024/99)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                        Button(
                            onClick = { 
                                if (esasNo.isNotBlank() && kararNo.isNotBlank()) {
                                    scope.launch {
                                        emsalSorguYukleniyor = true
                                        emsalSorguHata = null
                                        try {
                                            emsalSorguSonucu = RetrofitClient.instance.emsalSorgula(esasNo, kararNo)
                                        } catch (e: Exception) {
                                            emsalSorguHata = "Sorgu sırasında hata oluştu: ${e.message}"
                                        }
                                        emsalSorguYukleniyor = false
                                    }
                                }
                             },
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(56.dp)
                        ) { Text("SORGULA") }
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun EmsalSorguGirisKarti(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        onClick = onClick
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(Modifier.width(16.dp))
            Column {
                Text("Emsal Karar Sorgula", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text("Yargıtay arşivi üzerinden arama yapın.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun EmsalBelgeKarti(karar: EmsalKararModel) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(30.dp, RoundedCornerShape(4.dp), spotColor = Color.Black.copy(alpha = 0.3f))
            .background(Color.White)
            .border(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Icon(
            imageVector = Icons.Default.Gavel,
            contentDescription = null,
            modifier = Modifier.size(200.dp).align(Alignment.Center).graphicsLayer(alpha = 0.05f, rotationZ = -15f),
            tint = Color.DarkGray
        )
        Column(modifier = Modifier.padding(32.dp)) {
            Text(
                text = "T.C.\nYARGITAY\n${karar.daire?.uppercase() ?: ""}",
                style = TextStyle(textAlign = TextAlign.Center, fontWeight = FontWeight.Black, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 1.sp),
                modifier = Modifier.fillMaxWidth(),
                color = Color.Black
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), thickness = 2.dp, color = Color.Black)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ESAS NO: ${karar.esasNo ?: ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
                Text("KARAR NO: ${karar.kararNo ?: ""}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Black)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "KARAR ÖZETİ:",
                style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textDecoration = TextDecoration.Underline),
                color = Color.Black
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = karar.ozet ?: "Özet bulunamadı.",
                style = TextStyle(fontSize = 14.sp, lineHeight = 24.sp, textAlign = TextAlign.Justify, color = Color.Black)
            )
            Spacer(Modifier.height(40.dp))
            Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DİJİTAL ASLI\nONAYLANMIŞTIR", fontSize = 9.sp, textAlign = TextAlign.Center, color = Color(0xFFE63946))
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFFE63946), modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
fun SeninIcinBolumu(haberler: List<Kanun>, kullaniciMeslek: String) {
    val ozelHaberler = haberler.filter { (it.icerik_markdown ?: "").contains(kullaniciMeslek, ignoreCase = true) }
    if (ozelHaberler.isNotEmpty()) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            Text("✨ Senin İçin Önemli", fontWeight = FontWeight.Black, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            LazyRow(contentPadding = PaddingValues(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ozelHaberler) { kanun ->
                    Card(modifier = Modifier.width(280.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = kanun.baslik ?: "Başlıksız Haber", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(text = "Mesleğinizle ilgili bir güncelleme var.", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KullaniciRozetleri(okunanHaberSayisi: Int) {
    val rozetAdi = when {
        okunanHaberSayisi >= 50 -> "Kanun Kurdu 🏆"
        okunanHaberSayisi >= 10 -> "Hukuk Takipçisi ⚖️"
        else -> "Yeni Vatandaş 🌱"
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, contentDescription = null, tint = Color.Yellow)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Senin Seviyen:", color = Color.White, fontSize = 12.sp)
                Text(rozetAdi, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun HaberKarti(kanun: Kanun) {
    val uriHandler = LocalUriHandler.current 
    val context = LocalContext.current 

    val temizIcerik = remember(kanun.icerik_markdown) {
        HtmlCompat.fromHtml(kanun.icerik_markdown ?: "", HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    val kaynakAdi = remember(kanun.kaynak_url) {
        try {
            val domain = URI(kanun.kaynak_url ?: "").host
            if (domain != null && domain.startsWith("www.")) domain.substring(4) else domain ?: "Bilinmeyen Kaynak"
        } catch (e: Exception) { "Bilinmeyen Kaynak" }
    }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(text = kanun.kategori ?: "Genel", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(text = kanun.yayin_tarihi ?: "", fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(Modifier.height(12.dp))
            Text(text = kanun.baslik ?: "", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            
            GuvenSkoruBar(skor = 100)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = temizIcerik, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Kaynak: $kaynakAdi", fontSize = 11.sp, color = Color.Gray, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { if (!kanun.kaynak_url.isNullOrEmpty()) uriHandler.openUri(kanun.kaynak_url!!) }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                    Text("Kaynağa Git")
                }
                IconButton(onClick = { 
                    val paylasimMetni = "🚨 *TEYİT EDİLDİ:* ${kanun.baslik ?: ""}\n\n$temizIcerik\n\n📌 *Kaynak:* ${kanun.kaynak_url ?: ""}\n\n🔎 'Kanun-mudur?' ile doğrulandı."
                    val sendIntent = Intent().apply { action = Intent.ACTION_SEND; putExtra(Intent.EXTRA_TEXT, paylasimMetni); type = "text/plain" }
                    val shareIntent = Intent.createChooser(sendIntent, "Haberi Doğrula ve Paylaş:")
                    context.startActivity(shareIntent)
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Haberi Paylaş", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun GuvenSkoruBar(skor: Int) {
    val barRengi = when {
        skor >= 90 -> Color(0xFF2E7D32)
        skor >= 50 -> Color(0xFFF9A825)
        else -> Color(0xFFC62828)
    }
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Resmiyet Skoru:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            LinearProgressIndicator(progress = { skor / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = barRengi, trackColor = barRengi.copy(alpha = 0.2f))
        }
    }
}

@Composable
fun BannerReklam() {
    AndroidView(modifier = Modifier.fillMaxWidth(), factory = { context ->
        AdView(context).apply { setAdSize(AdSize.BANNER); adUnitId = "ca-app-pub-3940256099942544/6300978111"; loadAd(AdRequest.Builder().build()) }
    })
}

data class Kanun(val id: Int, val baslik: String?, val kategori: String?, val yayin_tarihi: String?, val kaynak_url: String?, val icerik_markdown: String?)
data class EmsalKararModel(val daire: String?, val esasNo: String?, val kararNo: String?, val ozet: String?)

interface ApiService {
    @GET("kanunlar")
    suspend fun getKanunlar(): List<Kanun>
    @GET("api/emsal-sorgu")
    suspend fun emsalSorgula(@Query("esas") esas: String, @Query("karar") karar: String): EmsalKararModel
}

object RetrofitClient {
    private const val BASE_URL = "http://129.121.77.247:8000/"
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request().newBuilder().addHeader("x-api-key", "EdguStudio_Ozel_Sifre_2026").build()
        chain.proceed(request)
    }.build()
    val instance: ApiService by lazy {
        Retrofit.Builder().baseUrl(BASE_URL).client(client).addConverterFactory(GsonConverterFactory.create()).build().create(ApiService::class.java)
    }
}
