package cz.ohybacka.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cz.ohybacka.BuildConfig
import cz.ohybacka.geo.CalcResult
import cz.ohybacka.geo.Drawing
import cz.ohybacka.geo.PrintMode
import cz.ohybacka.geo.ProfType
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.ui.semantics.Role
import cz.ohybacka.geo.elbow
import cz.ohybacka.geo.tee
import cz.ohybacka.pdf.OVERLAP
import cz.ohybacka.pdf.LETTERS
import cz.ohybacka.pdf.Split
import cz.ohybacka.pdf.plan
import cz.ohybacka.pdf.Render
import cz.ohybacka.update.Updater

private fun strokeIcon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = block)
    }.build()

private val ElbowIcon = strokeIcon("elbow") {
    moveTo(4f, 21f); lineTo(4f, 13f); lineTo(6.5f, 7.5f); lineTo(11.5f, 4.5f); lineTo(20f, 4.5f)
    moveTo(10f, 21f); lineTo(10f, 14.5f); lineTo(11f, 12f); lineTo(13.5f, 10.5f); lineTo(20f, 10.5f)
}
private val TeeIcon = strokeIcon("tee") {
    moveTo(2f, 13f); lineTo(8.5f, 13f); lineTo(8.5f, 3f)
    moveTo(15.5f, 3f); lineTo(15.5f, 13f); lineTo(22f, 13f)
    moveTo(2f, 20f); lineTo(22f, 20f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val dark = isDark(vm.themeMode)
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(vm.message) { vm.message?.let { snack.showSnackbar(it); vm.message = null } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Engineer Tool", style = MaterialTheme.typography.titleLarge)
                        Text("Ohýbačka · šablony řezů · ver.${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .75f))
                    }
                },
                actions = {
                    IconButton(onClick = { tab = 2 }) { Icon(Icons.AutoMirrored.Outlined.HelpOutline, "Návod") }
                    IconButton(onClick = { tab = 3 }) { Icon(Icons.Outlined.PersonAdd, "Pozvat uživatele") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (dark) HeaderDark else HeaderLight,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tab == 0, { tab = 0 }, { Icon(ElbowIcon, null) }, label = { Text("Koleno") })
                NavigationBarItem(tab == 1, { tab = 1 }, { Icon(TeeIcon, null) }, label = { Text("T-spoj") })
                NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) }, label = { Text("Návod") })
                NavigationBarItem(tab == 3, { tab = 3 }, { Icon(Icons.Outlined.Info, null) }, label = { Text("Info") })
            }
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> ElbowScreen(vm)
                1 -> TeeScreen(vm)
                2 -> GuideScreen()
                else -> InfoScreen(vm)
            }
        }
    }

    val up = vm.update
    if (up != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { if (vm.updateProgress == null) dismissed = true },
            icon = { Icon(Icons.Outlined.SystemUpdate, null) },
            title = { Text("Nová verze ver.${up.versionName}") },
            text = {
                Column {
                    Text("Máš ver.${BuildConfig.VERSION_NAME}, nová je ver.${up.versionName}. Aktualizace se stáhne a otevře se instalace.")
                    up.changes?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("Co je nového:", fontWeight = FontWeight.SemiBold)
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                    vm.updateProgress?.let {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth())
                        Text("Stahuji… ${(it * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
                    }
                    vm.updateError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (!Updater.canInstall(ctx)) Text("\nNejdřív povol pro tuto aplikaci „Instalovat neznámé aplikace“. Tlačítko tě tam přesměruje, pak se vrať a klepni znovu.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { Button(onClick = { vm.startUpdate(ctx) }, enabled = vm.updateProgress == null) { Text("Aktualizovat") } },
            dismissButton = { TextButton(onClick = { dismissed = true }, enabled = vm.updateProgress == null) { Text("Později") } },
        )
    }
}

/* ---------------- společné prvky ---------------- */

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun NumField(vm: MainViewModel, key: String, label: String, suffix: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = vm.fields[key] ?: "",
        onValueChange = { v -> vm.set(key, v.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text(label, maxLines = 1) },
        suffix = { Text(suffix) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun FieldRow(content: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) { content(Modifier.weight(1f)) }
}

@Composable
private fun ProfilePicker(options: List<ProfType>, selected: ProfType, onPick: (ProfType) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, p ->
            SegmentedButton(selected == p, { onPick(p) }, SegmentedButtonDefaults.itemShape(i, options.size)) { Text(p.label) }
        }
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked, onChange)
    }
}

@Composable
private fun ModePicker(selected: PrintMode, onPick: (PrintMode) -> Unit) {
    Text("Způsob tisku šablony", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Column(Modifier.selectableGroup()) {
        for (m in PrintMode.entries) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).selectable(selected == m, role = Role.RadioButton) { onPick(m) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected == m, onClick = null)
                Spacer(Modifier.width(10.dp))
                Text(m.label, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Results(vm: MainViewModel, res: CalcResult) {
    val pl = remember(res) { plan(res.draws) }
    if (res.warnings.isNotEmpty()) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Warning, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(res.warnings.joinToString("\n"), color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        val pages = pl?.pages?.size ?: 0
        for ((v, l) in res.stats + (pages.toString() to (if (pages == 1) "list A4 k tisku" else if (pages < 5) "listy A4 k tisku" else "listů A4 k tisku"))) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(v, style = StatValue, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(l, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
    Section("Boční pohled") {
        val a = MaterialTheme.colorScheme.primaryContainer.toArgb()
        val b = MaterialTheme.colorScheme.secondaryContainer.toArgb()
        val line = MaterialTheme.colorScheme.onSurface.toArgb()
        Canvas(Modifier.fillMaxWidth().height(220.dp)) {
            drawIntoCanvas { Render.side(it.nativeCanvas, res.polys, 0f, 0f, size.width, size.height, 2.5f, a, b, line) }
        }
    }
    res.draws.forEachIndexed { i, d -> pl?.splits?.getOrNull(i)?.let { TemplateCard(d, i, it) } }
    Section("Postup") {
        res.steps.forEachIndexed { i, t ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${i + 1}.", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(t, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun TemplateCard(d: Drawing, di: Int, sp: Split) {
    val n = sp.count
    Section(d.title) {
        Text(
            "Rozměr ${cz.ohybacka.geo.f1(d.w)} × ${cz.ohybacka.geo.f1(d.h)} mm · " +
                if (n == 1) "vejde se vcelku na list A4" else "$n ${if (n < 5) "díly" else "dílů"} ke slepení (čárkovaně)",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Canvas(
            Modifier.fillMaxWidth().aspectRatio((d.w / d.h).toFloat().coerceIn(0.3f, 8f)).clip(RoundedCornerShape(8.dp)).background(Color.White).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        ) {
            val s = minOf(size.width / d.w.toFloat(), size.height / d.h.toFloat())
            drawIntoCanvas { c -> val nc = c.nativeCanvas; nc.save(); nc.scale(s, s); Render.drawing(nc, d); nc.restore() }
            var k = 0
            for (r in 0 until sp.m) for (c in 0 until sp.k) {
                k++
                if (n > 1) drawRect(
                    Color(0xFFC1121F).copy(alpha = .6f),
                    topLeft = Offset(sp.x0(c).toFloat() * s, sp.y0(r).toFloat() * s),
                    size = Size(sp.w.toFloat() * s, sp.h.toFloat() * s),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                )
            }
        }
        if (n > 1) Text(
            "Díly ${(1..n).joinToString(", ") { "${LETTERS[di]}$it" }} jsou na listech popsané, slepíš je podle křížků.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActionBar(vm: MainViewModel, res: CalcResult) {
    val ctx = LocalContext.current
    Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { vm.print(ctx, res) }, enabled = !vm.busy, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Outlined.Print, null); Spacer(Modifier.width(8.dp)); Text("Tisknout")
            }
            OutlinedButton(onClick = { vm.sharePdf(ctx, res) }, enabled = !vm.busy, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Outlined.PictureAsPdf, null); Spacer(Modifier.width(8.dp)); Text("PDF")
            }
            if (vm.busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun ScreenFrame(vm: MainViewModel, res: CalcResult, inputs: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { inputs() }
            item { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { Results(vm, res) } }
            item {
                Text(
                    "Tiskni ve skutečné velikosti (měřítko 100 %, ne „Přizpůsobit stránce“). Na každém listu je kontrolní úsečka 50 mm. Rozměry jsou vnější, tloušťka stěny se zanedbává.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ActionBar(vm, res)
    }
}

/* ---------------- obrazovky ---------------- */

@Composable
fun ElbowScreen(vm: MainViewModel) {
    val p = vm.elbowParams()
    val res = remember(p) { elbow(p) }
    ScreenFrame(vm, res) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Section("Profil") {
                ProfilePicker(ProfType.entries, vm.elbowProf) { vm.elbowProf = it; vm.save() }
                FieldRow { m ->
                    NumField(vm, "k-a", when (vm.elbowProf) { ProfType.KRUH -> "Vnější průměr"; ProfType.CTVEREC -> "Strana"; else -> "Strana v rovině ohybu" }, "mm", m)
                    if (vm.elbowProf == ProfType.OBDELNIK) NumField(vm, "k-b", "Strana kolmo", "mm", m)
                }
            }
            Section("Ohyb") {
                FieldRow { m ->
                    NumField(vm, "k-uhel", "Úhel ohybu", "°", m)
                    NumField(vm, "k-n", "Počet svarů", "ks", m)
                }
                FieldRow { m ->
                    NumField(vm, "k-r", "Poloměr ohybu (osa)", "mm", m)
                    NumField(vm, "k-t", "Rovný konec", "mm", m)
                }
                ModePicker(vm.elbowMode) { vm.elbowMode = it; vm.save() }
            }
        }
    }
}

@Composable
fun TeeScreen(vm: MainViewModel) {
    val p = vm.teeParams()
    val res = remember(p) { tee(p) }
    ScreenFrame(vm, res) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Section("Hlavní (průběžná) trubka") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(vm.teeMainRound, { vm.teeMainRound = true; vm.save() }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("Kruh") }
                    SegmentedButton(!vm.teeMainRound, { vm.teeMainRound = false; vm.save() }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("Čtverec / obdélník") }
                }
                FieldRow { m ->
                    NumField(vm, "t-ha", if (vm.teeMainRound) "Vnější průměr" else "Šířka", "mm", m)
                    if (!vm.teeMainRound) NumField(vm, "t-hb", "Výška", "mm", m)
                }
            }
            Section("Odbočka") {
                ProfilePicker(ProfType.entries, vm.teeProf) { vm.teeProf = it; vm.save() }
                FieldRow { m ->
                    NumField(vm, "t-oa", when (vm.teeProf) { ProfType.KRUH -> "Vnější průměr"; ProfType.CTVEREC -> "Strana"; else -> "Podél hl. trubky" }, "mm", m)
                    if (vm.teeProf == ProfType.OBDELNIK) NumField(vm, "t-ob", "Napříč", "mm", m)
                }
                FieldRow { m ->
                    NumField(vm, "t-uhel", "Úhel odbočky", "°", m)
                    NumField(vm, "t-l", "Délka (kratší strana)", "mm", m)
                }
                ModePicker(vm.teeMode) { vm.teeMode = it; vm.save() }
            }
        }
    }
}

@Composable
fun InfoScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Section("Engineer Tool · Ohýbačka") {
            Text("Šablony řezů pro segmentová kolena a T-spoje z kruhových, čtvercových i obdélníkových profilů. Šablonu vytiskneš v měřítku 1:1 na A4, vystřihneš, obtočíš kolem trubky, obkreslíš a ořízneš bruskou.")
            Text("ver.${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { vm.checkUpdate(silent = false) }, enabled = !vm.checking) {
                    Icon(Icons.Outlined.SystemUpdate, null); Spacer(Modifier.width(8.dp)); Text("Zkontrolovat aktualizace")
                }
            }
            vm.lastCheckMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        InviteSection()
        Section("Vzhled") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Podle systému", "Světlý", "Tmavý").forEachIndexed { i, l ->
                    SegmentedButton(vm.themeMode == i, { vm.themeMode = i; vm.save() }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(l, maxLines = 1) }
                }
            }
        }
        Section("Jak tisknout a slepit") {
            val tips = listOf(
                "V tisku zvol formát A4 a měřítko 100 % (skutečná velikost). Na každém listu přeměř kontrolní úsečku 50 mm.",
                "Šablona delší než list se rozdělí na díly (A1, A2…), které se skládají na listy tak, aby jich bylo co nejméně. Navazující díl ustřihni po čáře ✂ a přilož na předchozí tak, aby se křížky kryly.",
                "Plná oblast je díl, který zůstává. Silné čáry jsou čáry řezu. Červené čáry značí vnitřní a vnější stranu, modré bok.",
                "Přesah na konci šablony slouží k podlepení, když šablonu obtočíš kolem trubky.",
                "Způsob tisku si vybereš: celý obvod, polovina obvodu (obkreslíš ji dvakrát, podruhé překlopenou), nebo dvě poloviny zrcadlově na jednom listu (rozstřihneš je, dolní otočíš o 180° a slepíš vedle horní).",
            )
            tips.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider()
                Text(t, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}


@Composable
private fun InviteSection() {
    val ctx = LocalContext.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val qr = remember { qrBitmap(Updater.apkDirect, 512) }
    Section("Pozvat dalšího uživatele") {
        Text("Pošli odkaz na stažení, nebo nech kamaráda naskenovat QR kód telefonem. Aplikace se mu pak bude sama aktualizovat.")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Image(
                qr, "QR kód s odkazem na stažení",
                Modifier.size(200.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(10.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { Updater.invite(ctx) }, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.Send, null); Spacer(Modifier.width(8.dp)); Text("Poslat odkaz")
            }
            OutlinedButton(onClick = { clip.setText(androidx.compose.ui.text.AnnotatedString(Updater.apkDirect)); copied = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                Text(if (copied) "Zkopírováno" else "Kopírovat odkaz")
            }
        }
        Text("Při instalaci je potřeba povolit „Instalovat neznámé aplikace“ pro prohlížeč nebo správce souborů.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun qrBitmap(text: String, size: Int): androidx.compose.ui.graphics.ImageBitmap {
    val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, size, size, mapOf(com.google.zxing.EncodeHintType.MARGIN to 1))
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val px = IntArray(size * size)
    for (y in 0 until size) for (x in 0 until size) px[y * size + x] = if (m.get(x, y)) 0xFF10131A.toInt() else 0xFFFFFFFF.toInt()
    bmp.setPixels(px, 0, size, 0, 0, size, size)
    return bmp.asImageBitmap()
}
