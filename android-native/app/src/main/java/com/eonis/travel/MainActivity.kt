package com.eonis.travel

import android.Manifest
import android.app.Activity
import android.speech.RecognizerIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.car.app.connection.CarConnection
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

data class FuelLog(val odometer: Double, val litres: Double, val cost: Double, val full: Boolean, val time: Long)
data class SpendLog(val title: String, val amount: Double, val category: String, val time: Long)
data class SavedPlace(val title: String, val lat: Double, val lon: Double, val kind: String)

object LocalData {
    private const val PREF = "eonis_travel_v1"
    private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    fun fuels(c: Context): List<FuelLog> = runCatching {
        val a = JSONArray(prefs(c).getString("fuels", "[]"))
        (0 until a.length()).map { val o=a.getJSONObject(it); FuelLog(o.getDouble("odo"),o.getDouble("litres"),o.getDouble("cost"),o.getBoolean("full"),o.getLong("time")) }
    }.getOrDefault(emptyList())
    fun addFuel(c: Context, x: FuelLog) {
        val a=JSONArray(); (fuels(c)+x).takeLast(100).forEach { a.put(JSONObject().put("odo",it.odometer).put("litres",it.litres).put("cost",it.cost).put("full",it.full).put("time",it.time)) }
        prefs(c).edit().putString("fuels",a.toString()).apply()
    }
    fun spends(c: Context): List<SpendLog> = runCatching {
        val a=JSONArray(prefs(c).getString("spends","[]"))
        (0 until a.length()).map { val o=a.getJSONObject(it); SpendLog(o.getString("title"),o.getDouble("amount"),o.getString("category"),o.getLong("time")) }
    }.getOrDefault(emptyList())
    fun addSpend(c: Context,x:SpendLog) {
        val a=JSONArray(); (spends(c)+x).takeLast(200).forEach { a.put(JSONObject().put("title",it.title).put("amount",it.amount).put("category",it.category).put("time",it.time)) }
        prefs(c).edit().putString("spends",a.toString()).apply()
    }
    fun places(c: Context): List<SavedPlace> = runCatching {
        val a=JSONArray(prefs(c).getString("places","[]"))
        (0 until a.length()).map { val o=a.getJSONObject(it); SavedPlace(o.getString("title"),o.getDouble("lat"),o.getDouble("lon"),o.getString("kind")) }
    }.getOrDefault(emptyList())
    fun addPlace(c: Context,x:SavedPlace) {
        val a=JSONArray(); (places(c)+x).take(0.coerceAtLeast(40)).forEach { a.put(JSONObject().put("title",it.title).put("lat",it.lat).put("lon",it.lon).put("kind",it.kind)) }
        prefs(c).edit().putString("places",a.toString()).apply()
    }
    fun tripKm(c: Context)=prefs(c).getFloat("trip_km",0f).toDouble()
    fun setTripKm(c: Context,v:Double)=prefs(c).edit().putFloat("trip_km",v.toFloat()).apply()
    fun tracking(c: Context)=prefs(c).getBoolean("tracking",false)
    fun setTracking(c: Context,v:Boolean)=prefs(c).edit().putBoolean("tracking",v).apply()
}

class MainActivity : ComponentActivity() {
    private var carProjectionActive by mutableStateOf(false)
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true || result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            ContextCompat.startForegroundService(this, Intent(this, TripLocationService::class.java))
            LocalData.setTracking(this,true)
        }
    }
    private val notificationLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CarConnection(this).type.observe(this) { connectionType ->
            carProjectionActive = connectionType == CarConnection.CONNECTION_TYPE_PROJECTION
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFC27B49),
                onPrimary = Color(0xFF21150E),
                secondary = Color(0xFF879078),
                onSecondary = Color(0xFF10170F),
                tertiary = Color(0xFFE2B987),
                background = Color(0xFF171F29),
                onBackground = Color(0xFFEEE6D8),
                surface = Color(0xFF202D38),
                onSurface = Color(0xFFEEE6D8),
                surfaceVariant = Color(0xFF293745),
                onSurfaceVariant = Color(0xFFABB2B5),
                outline = Color(0xFF46535D)
            )) {
                EonisHome(
                    context = this,
                    autoStartVoice = carProjectionActive,
                    onStartTracking = {
                        val p=mutableListOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION)
                        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        permissionLauncher.launch(p.toTypedArray())
                    },
                    onStopTracking = {
                        stopService(Intent(this,TripLocationService::class.java)); LocalData.setTracking(this,false)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EonisHome(context: Context, autoStartVoice: Boolean, onStartTracking:()->Unit, onStopTracking:()->Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf("Overview") }
    var odo by remember { mutableStateOf("") }; var litres by remember { mutableStateOf("") }; var fuelCost by remember { mutableStateOf("") }
    var full by remember { mutableStateOf(true) }
    var spendTitle by remember { mutableStateOf("") }; var spendAmount by remember { mutableStateOf("") }; var spendKind by remember { mutableStateOf("Food") }
    var placeTitle by remember { mutableStateOf("") }; var placeLat by remember { mutableStateOf("") }; var placeLon by remember { mutableStateOf("") }; var placeKind by remember { mutableStateOf("Fuel") }
    val fuels= remember(refresh) { LocalData.fuels(context).sortedBy { it.time } }
    val spends= remember(refresh) { LocalData.spends(context).sortedByDescending { it.time } }
    val places= remember(refresh) { LocalData.places(context) }
    val totalSpend=spends.sumOf { it.amount }
    val currency=NumberFormat.getCurrencyInstance(Locale("en","IN"))
    var voiceDraft by remember { mutableStateOf<SpendLog?>(null) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var autoVoiceStarted by remember { mutableStateOf(false) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            voiceDraft = parseVoiceExpense(spoken)
            if (voiceDraft == null) voiceError = if (spoken.isBlank()) "No speech was recognized. Try again." else "I could not find an amount in that phrase. Try saying: 500 rupees for food."
        }
    }
    val launchVoiceEntry: () -> Unit = {
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: add 500 rupees for food")
        }
        runCatching { voiceLauncher.launch(speechIntent) }
            .onFailure { voiceError = "Speech recognition is unavailable on this device. You can still enter the expense manually." }
    }
    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice && !autoVoiceStarted) {
            autoVoiceStarted = true
            launchVoiceEntry()
        }
    }
    Scaffold(containerColor=Color(0xFF171F29), topBar={ TopAppBar(title={ Text("EONIS",color=Color(0xFFEEE6D8)) }, colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xFF171F29))) }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal=16.dp), verticalArrangement=Arrangement.spacedBy(12.dp), contentPadding=PaddingValues(bottom=28.dp)) {
            item {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf("Overview","Fuel","Expenses","Places").forEach { name ->
                        FilterChip(selected=tab==name,onClick={tab=name},label={Text(name)})
                    }
                }
            }
            if(tab=="Overview") {
                item { Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF202D38)),shape=RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("TRIP DISTANCE",color=Color(0xFFE2B987),style=MaterialTheme.typography.labelMedium)
                        Text(String.format(Locale.US,"%.1f km",LocalData.tripKm(context)),color=Color(0xFFEEE6D8),style=MaterialTheme.typography.headlineLarge)
                        Text(if(LocalData.tracking(context)) "Trip tracking is active" else "Trip tracking is paused",color=Color(0xFFABB2B5))
                        Button(onClick={ if(LocalData.tracking(context)) onStopTracking() else onStartTracking() }) { Text(if(LocalData.tracking(context)) "Stop tracking" else "Start trip tracking") }
                    }
                } }
                item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    MetricCard("TRAVEL SPEND",currency.format(totalSpend),Modifier.weight(1f))
                    MetricCard("FUEL STOPS",fuels.size.toString(),Modifier.weight(1f))
                } }
                item { Text("Recent activity",color=Color(0xFFEEE6D8),style=MaterialTheme.typography.titleLarge) }
                items(spends.take(5)) { Text("• ${it.title}  ·  ${currency.format(it.amount)}",color=Color(0xFFABB2B5)) }
                item { Text("Fuel economy is calculated between full-tank fills only.",color=Color(0xFFE2B987)) }
            }
            if(tab=="Fuel") {
                item { Text("Log a fuel stop",color=Color(0xFFEEE6D8),style=MaterialTheme.typography.titleLarge) }
                item { OutlinedTextField(odo,{odo=it},label={Text("Odometer (km)")},modifier=Modifier.fillMaxWidth()) }
                item { OutlinedTextField(litres,{litres=it},label={Text("Fuel added (litres)")},modifier=Modifier.fillMaxWidth()) }
                item { OutlinedTextField(fuelCost,{fuelCost=it},label={Text("Total paid (₹)")},modifier=Modifier.fillMaxWidth()) }
                item { Row { Checkbox(full,{full=it}); Text("Full tank",Modifier.padding(top=12.dp),color=Color(0xFFEEE6D8)) } }
                item { Button(onClick={
                    val a=odo.toDoubleOrNull(); val b=litres.toDoubleOrNull(); val c=fuelCost.toDoubleOrNull()
                    if(a!=null && b!=null && c!=null && a>=0 && b>0 && c>=0) { LocalData.addFuel(context,FuelLog(a,b,c,full,System.currentTimeMillis())); odo="";litres="";fuelCost="";refresh++ }
                },modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.LocalGasStation,null); Spacer(Modifier.width(8.dp)); Text("Save fuel entry") } }
                items(fuels.asReversed().take(20)) { f -> Text("Odo ${f.odometer} km · ${f.litres} L · ₹${f.cost} ${if(f.full)"· Full tank" else ""}",color=Color(0xFFABB2B5)) }
                item {
                    val complete=fuels.filter { it.full }
                    if(complete.size>=2) {
                        val first=complete[complete.size-2]; val last=complete.last()
                        val km=last.odometer-first.odometer; val l=fuels.filter { it.time>first.time && it.time<=last.time }.sumOf { it.litres }
                        Text(if(km>0 && l>0) "Last full-to-full mileage: ${String.format(Locale.US,"%.2f",km/l)} km/L" else "Add increasing odometer readings for mileage.",color=Color(0xFFE2B987))
                    }
                }
            }
            if(tab=="Expenses") {
                item { Text("Add an expense",color=Color(0xFFEEE6D8),style=MaterialTheme.typography.titleLarge) }
                item {
                    Button(onClick=launchVoiceEntry,modifier=Modifier.fillMaxWidth()) { Text("🎙 Speak an expense") }
                }
                item { Text(if (autoStartVoice) "Android Auto is connected. Voice entry starts when EONIS opens. Review and confirm before saving." else "Speak an expense, review the amount and category, then confirm. Use only when safely stopped.",color=Color(0xFFE2B987),style=MaterialTheme.typography.bodySmall) }
                item { OutlinedTextField(spendTitle,{spendTitle=it},label={Text("What was it?")},modifier=Modifier.fillMaxWidth()) }
                item { OutlinedTextField(spendAmount,{spendAmount=it},label={Text("Amount (₹)")},modifier=Modifier.fillMaxWidth()) }
                item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf("Food","Toll","Parking","Other").forEach { FilterChip(selected=spendKind==it,onClick={spendKind=it},label={Text(it)}) } } }
                item { Button(onClick={ val n=spendAmount.toDoubleOrNull(); if(spendTitle.isNotBlank() && n!=null && n>=0) { LocalData.addSpend(context,SpendLog(spendTitle,n,spendKind,System.currentTimeMillis())); spendTitle="";spendAmount="";refresh++ } },modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(8.dp)); Text("Save expense") } }
                items(spends) { s -> Text("${s.category} · ${s.title} · ₹${s.amount}",color=Color(0xFFABB2B5)) }
            }
            if(tab=="Places") {
                item { Text("Saved arrival places",color=Color(0xFFEEE6D8),style=MaterialTheme.typography.titleLarge) }
                item { Text("Add stations or food stops you want EONIS to watch for. Arrival alerts appear after a 90-second dwell near a saved place while trip tracking is on.",color=Color(0xFFABB2B5)) }
                item { OutlinedTextField(placeTitle,{placeTitle=it},label={Text("Place name")},modifier=Modifier.fillMaxWidth()) }
                item { OutlinedTextField(placeLat,{placeLat=it},label={Text("Latitude")},modifier=Modifier.fillMaxWidth()) }
                item { OutlinedTextField(placeLon,{placeLon=it},label={Text("Longitude")},modifier=Modifier.fillMaxWidth()) }
                item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { listOf("Fuel","Food").forEach { FilterChip(selected=placeKind==it,onClick={placeKind=it},label={Text(it)}) } } }
                item { Button(onClick={ val a=placeLat.toDoubleOrNull(); val b=placeLon.toDoubleOrNull(); if(placeTitle.isNotBlank() && a!=null && b!=null && a in -90.0..90.0 && b in -180.0..180.0) { LocalData.addPlace(context,SavedPlace(placeTitle,a,b,placeKind));placeTitle="";placeLat="";placeLon="";refresh++ } },modifier=Modifier.fillMaxWidth()) { Text("Save place") } }
                items(places) { p -> Text("${p.kind} · ${p.title}  (${p.lat}, ${p.lon})",color=Color(0xFFABB2B5)) }
            }
        }
        voiceError?.let { message ->
            AlertDialog(
                onDismissRequest = { voiceError = null },
                title = { Text("Voice entry") },
                text = { Text(message) },
                confirmButton = { TextButton(onClick = { voiceError = null; launchVoiceEntry() }) { Text("Try again") } },
                dismissButton = { TextButton(onClick = { voiceError = null }) { Text("Close") } }
            )
        }
        voiceDraft?.let { draft ->
            AlertDialog(
                onDismissRequest={voiceDraft=null},
                title={Text("Confirm voice expense")},
                text={Text("I heard: ₹${String.format(Locale.US,"%.2f",draft.amount)} · ${draft.category}\n${draft.title}\n\nSave this expense?")},
                confirmButton={ Button(onClick={
                    LocalData.addSpend(context,draft)
                    voiceDraft=null
                    refresh++
                }) { Text("Save expense") } },
                dismissButton={ TextButton(onClick={voiceDraft=null}) { Text("Try again") } }
            )
        }
    }
}

private fun parseVoiceExpense(raw:String): SpendLog? {
    if(raw.isBlank()) return null
    val amount=Regex("""(?:₹|rs\.?|rupees?\s*)?(\d+(?:\.\d{1,2})?)""",RegexOption.IGNORE_CASE)
        .find(raw)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
    val lower=raw.lowercase(Locale.ROOT)
    val category=when {
        listOf("fuel","petrol","diesel","gas station").any { it in lower } -> "Fuel"
        listOf("toll","fastag").any { it in lower } -> "Toll"
        "parking" in lower -> "Parking"
        listOf("food","meal","restaurant","lunch","dinner","breakfast","coffee","snack").any { it in lower } -> "Food"
        else -> "Other"
    }
    val title=when(category) {
        "Fuel" -> "Fuel"
        "Toll" -> "Toll"
        "Parking" -> "Parking"
        "Food" -> "Food"
        else -> raw.take(60)
    }
    return SpendLog(title,amount,category,System.currentTimeMillis())
}

@Composable private fun MetricCard(label:String,value:String,modifier:Modifier=Modifier) {
    Card(modifier,colors=CardDefaults.cardColors(containerColor=Color(0xFF202D38)),shape=RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp)) { Text(label,color=Color(0xFFE2B987),style=MaterialTheme.typography.labelSmall); Text(value,color=Color(0xFFEEE6D8),style=MaterialTheme.typography.titleLarge) }
    }
}
