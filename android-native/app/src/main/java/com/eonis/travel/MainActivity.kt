package com.eonis.travel

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.car.app.connection.CarConnection
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

data class FuelLog(val odometer:Double,val litres:Double,val cost:Double,val full:Boolean,val time:Long)
data class SpendLog(val title:String,val amount:Double,val category:String,val time:Long)
data class SavedPlace(val title:String,val lat:Double,val lon:Double,val kind:String)
data class TaskItem(val id:String,val title:String,val done:Boolean,val priority:String,val due:String,val category:String,val time:Long,val updatedAt:Long=time)
data class CalendarItem(val id:String,val title:String,val place:String,val time:Long)
data class NoteItem(val id:String,val title:String,val body:String,val time:Long,val updatedAt:Long=time)
data class LedgerEvent(val id:String,val name:String,val kind:String,val opening:Double,val date:Long)
data class LedgerEntry(val id:String,val eventId:String,val title:String,val amount:Double,val kind:String,val category:String,val payment:String,val time:Long)

object LocalData {
    private const val PREF="eonis_travel_v1"
    private fun p(c:Context)=c.getSharedPreferences(PREF,Context.MODE_PRIVATE)
    fun fuels(c:Context)=runCatching{val a=JSONArray(p(c).getString("fuels","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);FuelLog(o.getDouble("odo"),o.getDouble("litres"),o.getDouble("cost"),o.getBoolean("full"),o.getLong("time"))}}.getOrDefault(emptyList())
    fun addFuel(c:Context,x:FuelLog){val a=JSONArray();(fuels(c)+x).takeLast(100).forEach{a.put(JSONObject().put("odo",it.odometer).put("litres",it.litres).put("cost",it.cost).put("full",it.full).put("time",it.time))};p(c).edit().putString("fuels",a.toString()).apply()}
    fun spends(c:Context)=runCatching{val a=JSONArray(p(c).getString("spends","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);SpendLog(o.getString("title"),o.getDouble("amount"),o.getString("category"),o.getLong("time"))}}.getOrDefault(emptyList())
    fun addSpend(c:Context,x:SpendLog){val a=JSONArray();(spends(c)+x).takeLast(300).forEach{a.put(JSONObject().put("title",it.title).put("amount",it.amount).put("category",it.category).put("time",it.time))};p(c).edit().putString("spends",a.toString()).apply()}
    fun places(c:Context)=runCatching{val a=JSONArray(p(c).getString("places","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);SavedPlace(o.getString("title"),o.getDouble("lat"),o.getDouble("lon"),o.getString("kind"))}}.getOrDefault(emptyList())
    fun addPlace(c:Context,x:SavedPlace){val a=JSONArray();(places(c)+x).takeLast(40).forEach{a.put(JSONObject().put("title",it.title).put("lat",it.lat).put("lon",it.lon).put("kind",it.kind))};p(c).edit().putString("places",a.toString()).apply()}
    fun tasks(c:Context)=runCatching{val a=JSONArray(p(c).getString("tasks","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);TaskItem(o.getString("id"),o.getString("title"),o.getBoolean("done"),o.getString("priority"),o.getString("due"),o.getString("category"),o.getLong("time"),o.optLong("updatedAt",o.getLong("time")))}}.getOrDefault(emptyList())
    fun saveTasks(c:Context,x:List<TaskItem>){val a=JSONArray();x.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("done",it.done).put("priority",it.priority).put("due",it.due) .put("category",it.category).put("time",it.time).put("updatedAt",it.updatedAt))};p(c).edit().putString("tasks",a.toString()).apply()}
    fun events(c:Context)=runCatching{val a=JSONArray(p(c).getString("events","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);CalendarItem(o.getString("id"),o.getString("title"),o.getString("place"),o.getLong("time"))}}.getOrDefault(emptyList())
    fun saveEvents(c:Context,x:List<CalendarItem>){val a=JSONArray();x.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title).put("place",it.place).put("time",it.time))};p(c).edit().putString("events",a.toString()).apply()}
    fun notes(c:Context)=runCatching{val a=JSONArray(p(c).getString("notes","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);NoteItem(o.getString("id"),o.getString("title"),o.getString("body"),o.getLong("time"),o.optLong("updatedAt",o.getLong("time")))}}.getOrDefault(emptyList())
    fun saveNotes(c:Context,x:List<NoteItem>){val a=JSONArray();x.forEach{a.put(JSONObject().put("id",it.id).put("title",it.title) .put("body",it.body).put("time",it.time).put("updatedAt",it.updatedAt))};p(c).edit().putString("notes",a.toString()).apply()}
    fun ledgerEvents(c:Context)=runCatching{val a=JSONArray(p(c).getString("ledger_events","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);LedgerEvent(o.getString("id"),o.getString("name"),o.getString("kind"),o.getDouble("opening"),o.getLong("date"))}}.getOrDefault(emptyList())
    fun saveLedgerEvents(c:Context,x:List<LedgerEvent>){val a=JSONArray();x.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("kind",it.kind).put("opening",it.opening).put("date",it.date))};p(c).edit().putString("ledger_events",a.toString()).apply()}
    fun ledgerEntries(c:Context)=runCatching{val a=JSONArray(p(c).getString("ledger_entries","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);LedgerEntry(o.getString("id"),o.getString("eventId"),o.getString("title"),o.getDouble("amount"),o.getString("kind"),o.getString("category"),o.getString("payment"),o.getLong("time"))}}.getOrDefault(emptyList())
    fun saveLedgerEntries(c:Context,x:List<LedgerEntry>){val a=JSONArray();x.forEach{a.put(JSONObject().put("id",it.id).put("eventId",it.eventId).put("title",it.title).put("amount",it.amount).put("kind",it.kind).put("category",it.category).put("payment",it.payment).put("time",it.time))};p(c).edit().putString("ledger_entries",a.toString()).apply()}
    fun tripKm(c:Context)=p(c).getFloat("trip_km",0f).toDouble()
    fun setTripKm(c:Context,v:Double)=p(c).edit().putFloat("trip_km",v.toFloat()).apply()
    fun tracking(c:Context)=p(c).getBoolean("tracking",false)
    fun setTracking(c:Context,v:Boolean)=p(c).edit().putBoolean("tracking",v).apply()
    fun dark(c:Context)=p(c).getBoolean("dark",false)
    fun setDark(c:Context,v:Boolean)=p(c).edit().putBoolean("dark",v).apply()
    fun profile(c:Context)=p(c).getString("profile_name","")?:""
    fun setProfile(c:Context,v:String)=p(c).edit().putString("profile_name",v).apply()
}

private val IvoryBg=Color(0xFFF1EADF)
private val IvoryPaper=Color(0xFFFBF7F0)
private val IvoryPanel=Color(0xFFE8DFD2)
private val Ink=Color(0xFF29313A)
private val Muted=Color(0xFF777B78)
private val Copper=Color(0xFFB96F3E)
private val CopperSoft=Color(0xFFF2E3D7)
private val Olive=Color(0xFF68745C)
private val Navy=Color(0xFF202D38)
private data class NavItem(val title:String,val icon:ImageVector)
private val navItems=listOf(
 NavItem("Today",Icons.Filled.Home),NavItem("Tasks",Icons.Filled.CheckCircle),
 NavItem("Calendar",Icons.Filled.CalendarMonth),NavItem("Timeline",Icons.Filled.Timeline),
 NavItem("Planner",Icons.Filled.AutoAwesome),NavItem("Notes",Icons.Filled.StickyNote2),
 NavItem("Insights",Icons.Filled.Insights),NavItem("Accounting",Icons.Filled.AccountBalanceWallet),NavItem("Expenses",Icons.Filled.ReceiptLong),NavItem("Account & Sync",Icons.Filled.Cloud),
 NavItem("Travel",Icons.Filled.DirectionsCar),NavItem("Browser",Icons.Filled.Language),NavItem("Feature Lab",Icons.Filled.Tune),NavItem("Settings",Icons.Filled.Settings)
)
private fun key()=java.util.UUID.randomUUID().toString()
private fun cash(v:Double)=NumberFormat.getCurrencyInstance(Locale("en","IN")).format(v)
private fun date(v:Long,pattern:String="EEE, d MMM")=SimpleDateFormat(pattern,Locale.getDefault()).format(Date(v))

class MainActivity:ComponentActivity(){
 private var carProjectionActive by mutableStateOf(false)
 private val permissionLauncher=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){r->if(r[Manifest.permission.ACCESS_FINE_LOCATION]==true||r[Manifest.permission.ACCESS_COARSE_LOCATION]==true){ContextCompat.startForegroundService(this,Intent(this,TripLocationService::class.java));LocalData.setTracking(this,true)}}
 private val notificationLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);CarConnection(this).type.observe(this){carProjectionActive=it==CarConnection.CONNECTION_TYPE_PROJECTION}
  setContent{var dark by remember{mutableStateOf(LocalData.dark(this))};val scheme=if(dark)darkColorScheme(primary=Color(0xFFC27B49),secondary=Color(0xFF879078),tertiary=Color(0xFFE2B987),background=Color(0xFF171F29),surface=Color(0xFF202D38),surfaceVariant=Color(0xFF293745),onBackground=Color(0xFFEEE6D8),onSurface=Color(0xFFEEE6D8),onSurfaceVariant=Color(0xFFABB2B5))else lightColorScheme(primary=Copper,onPrimary=Color.White,secondary=Olive,tertiary=Color(0xFFD49A65),background=IvoryBg,surface=IvoryPaper,surfaceVariant=IvoryPanel,onBackground=Ink,onSurface=Ink,onSurfaceVariant=Muted,outline=Color(0xFFDDD2C5))
   MaterialTheme(colorScheme=scheme){EonisHome(this,carProjectionActive,{val p=mutableListOf(Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION);if(Build.VERSION.SDK_INT>=33&&ContextCompat.checkSelfPermission(this,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);permissionLauncher.launch(p.toTypedArray())},{stopService(Intent(this,TripLocationService::class.java));LocalData.setTracking(this,false)},dark){dark=it;LocalData.setDark(this,it)}}
  }
 }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun EonisHome(context:Context,autoVoice:Boolean,startTrip:()->Unit,stopTrip:()->Unit,dark:Boolean,setDark:(Boolean)->Unit){
 var page by remember{mutableStateOf(if((context as? Activity)?.intent?.getBooleanExtra("eonis_open_travel",false)==true) "Travel" else "Today")};var drawerOpen by remember{mutableStateOf(false)};val drawerState=rememberDrawerState(DrawerValue.Closed)
 LaunchedEffect(drawerOpen){if(drawerOpen)drawerState.open()else drawerState.close()}
 var refresh by remember{mutableIntStateOf(0)};var search by remember{mutableStateOf("")};var filter by remember{mutableStateOf("All")}
 var taskTitle by remember{mutableStateOf("")};var showTask by remember{mutableStateOf(false)}
 var eventTitle by remember{mutableStateOf("")};var showEvent by remember{mutableStateOf(false)}
 var noteTitle by remember{mutableStateOf("")};var showNote by remember{mutableStateOf(false)}
 var spendTitle by remember{mutableStateOf("")};var spendAmount by remember{mutableStateOf("")};var spendCategory by remember{mutableStateOf("Food")};var showSpend by remember{mutableStateOf(false)}
 var odo by remember{mutableStateOf("")};var litres by remember{mutableStateOf("")};var fuelCost by remember{mutableStateOf("")};var full by remember{mutableStateOf(true)};var showFuel by remember{mutableStateOf(false)}
 var placeTitle by remember{mutableStateOf("")};var placeLat by remember{mutableStateOf("")};var placeLon by remember{mutableStateOf("")};var placeKind by remember{mutableStateOf("Fuel")};var showPlace by remember{mutableStateOf(false)}
 var ledgerName by remember{mutableStateOf("")};var ledgerKind by remember{mutableStateOf("Daily")};var ledgerOpening by remember{mutableStateOf("0")};var showLedger by remember{mutableStateOf(false)}
 var entryTitle by remember{mutableStateOf("")};var entryAmount by remember{mutableStateOf("")};var entryKind by remember{mutableStateOf("expense")};var entryCategory by remember{mutableStateOf("Food")};var entryPayment by remember{mutableStateOf("UPI")};var showEntry by remember{mutableStateOf(false)};var selectedLedger by remember{mutableStateOf("")}
 var featureSearch by remember{mutableStateOf("")};var featureCategory by remember{mutableStateOf("All")};var selectedFeatureIds by remember{mutableStateOf(FeatureCatalogStore.selected(context))}
 var profileName by remember{mutableStateOf(LocalData.profile(context))};var browserQuery by remember{mutableStateOf("https://www.google.com")};var status by remember{mutableStateOf("")};var voiceDraft by remember{mutableStateOf<SpendLog?>(null)};var voiceStarted by remember{mutableStateOf(false)}
 val voiceLauncher=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){r->if(r.resultCode==Activity.RESULT_OK){val phrase=r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty();val amount=Regex("""(?:₹|rs\.?|rupees?\s*)?(\d+(?:\.\d{1,2})?)""",RegexOption.IGNORE_CASE).find(phrase)?.groupValues?.get(1)?.toDoubleOrNull();val lower=phrase.lowercase();val category=when{"petrol" in lower||"diesel" in lower||"fuel" in lower->"Fuel";"toll" in lower->"Toll";"parking" in lower->"Parking";"food" in lower||"lunch" in lower||"dinner" in lower||"coffee" in lower->"Food";else->"Other"};if(amount!=null)voiceDraft=SpendLog(category,amount,category,System.currentTimeMillis())else status="Could not detect an amount. Try saying 500 rupees for food."}}
 fun speak(){val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag());putExtra(RecognizerIntent.EXTRA_PROMPT,"Say: 500 rupees for food")};runCatching{voiceLauncher.launch(i)}.onFailure{status="Speech recognition is unavailable."}}
 LaunchedEffect(autoVoice){if(autoVoice&&!voiceStarted){voiceStarted=true;speak()}}
 val tasks=remember(refresh){LocalData.tasks(context).sortedByDescending{it.time}};val events=remember(refresh){LocalData.events(context).sortedBy{it.time}};val notes=remember(refresh){LocalData.notes(context).sortedByDescending{it.time}}
 val fuels=remember(refresh){LocalData.fuels(context).sortedByDescending{it.time}};val spends=remember(refresh){LocalData.spends(context).sortedByDescending{it.time}};val places=remember(refresh){LocalData.places(context)}
 val ledgers=remember(refresh){LocalData.ledgerEvents(context)};val entries=remember(refresh){LocalData.ledgerEntries(context)}
 val open=tasks.filter{!it.done};val done=tasks.filter{it.done};val totalSpend=spends.sumOf{it.amount};val selected=ledgers.firstOrNull{it.id==selectedLedger}?:ledgers.firstOrNull()
 val selectedEntries=entries.filter{selected!=null&&it.eventId==selected.id}.sortedBy{it.time};val balance=(selected?.opening?:0.0)+selectedEntries.sumOf{if(it.kind=="income")it.amount else -it.amount}
 ModalNavigationDrawer(drawerState=drawerState,drawerContent={
  ModalDrawerSheet(drawerContainerColor=MaterialTheme.colorScheme.surface){
   Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp,vertical=24.dp)){Text("E O N I S",fontSize=20.sp,letterSpacing=4.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface);Text("YOUR TIME. YOUR UNIVERSE.",fontSize=8.sp,letterSpacing=1.6.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=6.dp));Spacer(Modifier.height(25.dp));Text("WORKSPACE",fontSize=9.sp,letterSpacing=2.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,fontWeight=FontWeight.Bold)}
   navItems.forEach{n->NavigationDrawerItem(label={Text(n.title,fontSize=14.sp,fontWeight=if(page==n.title)FontWeight.SemiBold else FontWeight.Normal)},icon={Icon(n.icon,null)},selected=page==n.title,onClick={page=n.title;drawerOpen=false},modifier=Modifier.padding(horizontal=12.dp,vertical=3.dp).heightIn(min=52.dp),colors=NavigationDrawerItemDefaults.colors(selectedContainerColor=MaterialTheme.colorScheme.secondaryContainer,selectedIconColor=MaterialTheme.colorScheme.primary,selectedTextColor=MaterialTheme.colorScheme.onSecondaryContainer,unselectedTextColor=MaterialTheme.colorScheme.onSurfaceVariant))}
   Spacer(Modifier.height(18.dp));Text("COPPER HORIZON  ·  NATIVE",fontSize=9.sp,letterSpacing=1.2.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(22.dp))
  }
 }){
 Scaffold(containerColor=MaterialTheme.colorScheme.background,topBar={TopAppBar(title={Column{Text("EONIS",fontSize=17.sp,letterSpacing=3.sp,fontWeight=FontWeight.Bold);Text(page.uppercase(),fontSize=9.sp,letterSpacing=1.6.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}},navigationIcon={IconButton(onClick={drawerOpen=true}){Icon(Icons.Filled.Menu,"Navigation")}},actions={Text(date(System.currentTimeMillis(),"EEE, d MMM"),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(end=15.dp))},colors=TopAppBarDefaults.topAppBarColors(containerColor=MaterialTheme.colorScheme.surface))}){pad->
  LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(horizontal=18.dp,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
   when(page){
    "Today"->{
     item{Column{Text(if(profileName.isBlank())"Your day, in view." else "Good day, "+profileName.substringBefore(" ")+".",fontSize=29.sp,fontWeight=FontWeight.SemiBold);Text("A clearer picture of your time, plans and journeys.",fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=5.dp))}}
     item{ProgressPanel(done.size,tasks.size)}
     item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric("OPEN TASKS",open.size.toString(),Icons.Filled.CheckCircle,Modifier.weight(1f));Metric("TRAVEL SPEND",cash(totalSpend),Icons.Filled.Wallet,Modifier.weight(1f))}}
     item{TripPanel(LocalData.tripKm(context),LocalData.tracking(context),startTrip,stopTrip)}
     item{SectionTitle("Today's focus","A little progress goes a long way.")}
     if(open.isEmpty())item{EmptyPanel("Nothing pressing right now","Add a task when something needs your attention.")}
     items(open.take(4)){t->TaskCard(t,{LocalData.saveTasks(context,tasks.map{v->if(v.id==t.id)v.copy(done=!v.done,updatedAt=System.currentTimeMillis())else v});refresh++},{LocalData.saveTasks(context,tasks.filterNot{v->v.id==t.id});refresh++})}
     item{SectionTitle("Recent activity","Your latest entries, in one place.")}
     items((spends.take(3).map{it.category+" · "+it.title to cash(it.amount)}+fuels.take(2).map{"Fuel stop" to cash(it.cost)}).take(5)){PairRow(it.first,it.second,Icons.Filled.ReceiptLong)}
    }
    "Tasks"->{
     item{Intro("Tasks","Keep the next steps clear and manageable.",open.size.toString()+" open · "+done.size+" completed")}
     item{Button(onClick={showTask=true},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp)){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("Add a task")}}
     item{OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),singleLine=true,leadingIcon={Icon(Icons.Filled.Search,null)},placeholder={Text("Search tasks")},shape=RoundedCornerShape(14.dp))}
     item{Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("All","Open","Completed","High").forEach{FilterChip(selected=filter==it,onClick={filter=it},label={Text(it,fontSize=11.sp)})}}}
     val visible=tasks.filter{t->(filter=="All"||filter=="Open"&&!t.done||filter=="Completed"&&t.done||filter=="High"&&(t.priority=="High"||t.priority=="Urgent"))&&(search.isBlank()||t.title.contains(search,true))}
     if(visible.isEmpty())item{EmptyPanel("A clear list","Add a task or change the filter to see more.")}
     items(visible){t->TaskCard(t,{LocalData.saveTasks(context,tasks.map{v->if(v.id==t.id)v.copy(done=!v.done)else v});refresh++},{LocalData.saveTasks(context,tasks.filterNot{v->v.id==t.id});refresh++})}
    }
    "Calendar"->{
     item{Intro("Calendar","The dates and plans you have coming up.",events.size.toString()+" saved events")}
     item{Button(onClick={showEvent=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("Add calendar event")}}
     if(events.isEmpty())item{EmptyPanel("Your calendar is open","Add a date, a plan or something worth remembering.")}
     items(events){e->InfoPanel(Icons.Filled.CalendarMonth,e.title,date(e.time,"EEE, d MMM · h:mm a"),if(e.place.isBlank())"No location added" else e.place)}
    }
    "Timeline"->{
     item{Intro("Timeline","A chronological view of your recent activity.","Latest first")}
     val activity=(tasks.map{Triple(it.time,if(it.done)"Task completed" else "Task created",it.title)}+events.map{Triple(it.time,"Calendar event",it.title)}+spends.map{Triple(it.time,"Expense · "+it.category,it.title)}+fuels.map{Triple(it.time,"Fuel stop","Fuel entry saved")}).sortedByDescending{it.first}
     if(activity.isEmpty())item{EmptyPanel("Your story starts here","Tasks, plans and travel entries will appear here.")}
     items(activity){TimelineItem(it.first,it.second,it.third)}
    }
    "Planner"->{
     item{Intro("Planner","Shape a day that has room to breathe.","Choose a starting rhythm")}
     item{PlannerPanel("Weekday rhythm","A steady start, focused work and space between blocks",listOf("Morning routine · 7:00 AM","Focus block · 9:00 AM","Lunch / reset · 1:00 PM","Wrap-up · 5:00 PM"))}
     item{PlannerPanel("Weekend","Keep the structure light and leave space for yourself",listOf("Slow morning · 9:00 AM","Personal project · 11:00 AM","Outdoors / errands · 3:00 PM"))}
     item{InfoPanel(Icons.Filled.Timer,"Focus session","25 minutes","Start a quiet focus block.")}
    }
    "Notes"->{
     item{Intro("Notes","A place for ideas, reminders and loose thoughts.",notes.size.toString()+" notes")}
     item{Button(onClick={showNote=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("Create note")}}
     if(notes.isEmpty())item{EmptyPanel("Keep a thought here","Write down something you want beside your plans.")}
     items(notes){n->NoteEditor(n,{updated->LocalData.saveNotes(context,notes.map{if(it.id==n.id)updated else it});refresh++},{LocalData.saveNotes(context,notes.filterNot{it.id==n.id});refresh++})}
    }
    "Insights"->{
     val percent=if(tasks.isEmpty())0 else done.size*100/tasks.size
     item{Intro("Insights","A gentle look at the work and journeys you've logged.","Your progress at a glance")}
     item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric("COMPLETED",done.size.toString(),Icons.Filled.CheckCircle,Modifier.weight(1f));Metric("OPEN",open.size.toString(),Icons.Filled.PendingActions,Modifier.weight(1f))}}
     item{InfoPanel(Icons.Filled.Insights,"Task completion",percent.toString()+"%","Of your current task list.")}
     item{InfoPanel(Icons.Filled.Wallet,"Recorded spending",cash(totalSpend),spends.size.toString()+" expense entries saved on this device.")}
     item{InfoPanel(Icons.Filled.LocalGasStation,"Fuel entries",fuels.size.toString(),"Mileage is calculated between full-tank fills.")}
     item{ProgressPanel(done.size,tasks.size)}
    }
    "Accounting"->{
     item{Intro("Accounting","Every rupee tracked. Every event balanced.","Your personal ledger")}
     item{Button(onClick={showLedger=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("New event / ledger")}}
     if(ledgers.isEmpty())item{EmptyPanel("Start your first ledger","Create a Daily, Travel or Custom event and set its opening balance.")}
     else{
      item{SectionTitle("YOUR LEDGERS","Choose an event to view its balance.")}
      items(ledgers){e->LedgerCard(e,selected?.id==e.id){selectedLedger=e.id}}
      selected?.let{e->
       item{BalancePanel(e.name,balance,e.opening,selectedEntries.filter{it.kind=="income"}.sumOf{it.amount},selectedEntries.filter{it.kind=="expense"}.sumOf{it.amount})}
       item{Button(onClick={selectedLedger=e.id;showEntry=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("Add transaction")}}
       item{SectionTitle("Transactions",selectedEntries.size.toString()+" entries · "+e.kind)}
       if(selectedEntries.isEmpty())item{EmptyPanel("No transactions yet","Add an income or expense to begin this ledger.")}
       items(selectedEntries.reversed()){x->InfoPanel(if(x.kind=="income")Icons.Filled.TrendingUp else Icons.Filled.ReceiptLong,x.title,x.category+" · "+date(x.time),(if(x.kind=="income") "+" else "−")+cash(x.amount)+" · "+x.payment)}
      }
     }
    }
    "Expenses"->{
     val monthKey=SimpleDateFormat("yyyy-MM",Locale.US).format(Date())
     val monthSpends=spends.filter{SimpleDateFormat("yyyy-MM",Locale.US).format(Date(it.time))==monthKey}
     val monthTotal=monthSpends.sumOf{it.amount}
     item{Intro("Expenses","A simple place to record and review every rupee.","${spends.size} saved entries")}
     item{Panel{
      Text("TOTAL SPENDING",fontSize=9.sp,letterSpacing=1.5.sp,color=Copper,fontWeight=FontWeight.Bold)
      Text(cash(totalSpend),fontSize=34.sp,fontWeight=FontWeight.SemiBold)
      Text("All recorded expenses",fontSize=11.sp,color=Muted)
      Divider(color=MaterialTheme.colorScheme.outlineVariant)
      Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
       Column(Modifier.weight(1f)){Text("THIS MONTH",fontSize=9.sp,color=Muted);Text(cash(monthTotal),fontSize=17.sp,fontWeight=FontWeight.SemiBold)}
       Column(Modifier.weight(1f)){Text("THIS MONTH'S ENTRIES",fontSize=9.sp,color=Muted);Text(monthSpends.size.toString(),fontSize=17.sp,fontWeight=FontWeight.SemiBold)}
      }
     }}
     item{Button(onClick={showSpend=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Spacer(Modifier.width(8.dp));Text("Add an expense")}}
     item{SectionTitle("RECENT EXPENSES","Newest entries first.")}
     if(spends.isEmpty())item{EmptyPanel("No expenses recorded yet","Tap Add an expense to enter your first purchase.")}
     items(spends){s->InfoPanel(Icons.Filled.ReceiptLong,s.title,cash(s.amount),s.category+" · "+date(s.time,"EEE, d MMM · h:mm a"))}
    }
    "Account & Sync"->{
     item{Intro("Account & Sync","Sign in once, then sync your EONIS workspace.","Supabase cloud account")}
     item{CloudAccountPanel(context){refresh++}}
    }
    "Travel"->{
     item{Intro("Travel","Fuel, food, stays and every stop.","Your vehicle companion")}
     item{TripPanel(LocalData.tripKm(context),LocalData.tracking(context),startTrip,stopTrip)}
     item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric("FUEL STOPS",fuels.size.toString(),Icons.Filled.LocalGasStation,Modifier.weight(1f));Metric("TRAVEL SPEND",cash(totalSpend),Icons.Filled.Wallet,Modifier.weight(1f))}}
     item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={showFuel=true},modifier=Modifier.weight(1f)){Icon(Icons.Filled.LocalGasStation,null);Text("Fuel log")};OutlinedButton(onClick={showSpend=true},modifier=Modifier.weight(1f)){Icon(Icons.Filled.Add,null);Text("Expense")}}}
     val fullFuels=fuels.filter{it.full}.sortedBy{it.time};val mileage=if(fullFuels.size>=2){val a=fullFuels[fullFuels.size-2];val b=fullFuels.last();val l=fuels.filter{it.time>a.time&&it.time<=b.time}.sumOf{it.litres};if(b.odometer>a.odometer&&l>0)(b.odometer-a.odometer)/l else null}else null
     item{InfoPanel(Icons.Filled.Speed,"Latest mileage",mileage?.let{"%.2f km/L".format(Locale.US,it)}?:"Add two full-tank fills","Full-to-full estimate using odometer readings.")}
     item{SectionTitle("Saved places","Arrival alerts for places you choose.")}
     item{OutlinedButton(onClick={showPlace=true},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.Add,null);Text("Add saved place")}}
     items(places){p->InfoPanel(if(p.kind=="Fuel")Icons.Filled.LocalGasStation else Icons.Filled.Restaurant,p.title,p.kind,p.lat.toString()+", "+p.lon)}
     item{SectionTitle("Recent expenses","Fuel, parking, tolls and food.")}
     items(spends.take(12)){s->PairRow(s.category+" · "+s.title,cash(s.amount),Icons.Filled.ReceiptLong)}
    }
    "Browser"->{
     item{Intro("Browser","Look something up without leaving your workspace.","Secure Android browser")}
     item{OutlinedTextField(browserQuery,{browserQuery=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Website or search")},leadingIcon={Icon(Icons.Filled.Language,null)})}
     item{Button(onClick={var u=browserQuery.trim();if(u.isNotBlank()){if(!u.startsWith("http"))u=if(u.contains(" "))"https://www.google.com/search?q="+Uri.encode(u) else "https://"+u;runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(u)))}.onFailure{status="Could not open this address."}}},modifier=Modifier.fillMaxWidth()){Icon(Icons.Filled.OpenInBrowser,null);Spacer(Modifier.width(8.dp));Text("Open in browser")}}
     item{EmptyPanel("A familiar web, one tap away","EONIS opens pages in Android's system browser. It never changes your navigation route.")}
    }

    "Feature Lab"->{
     val visibleFeatures=FeatureCatalog.features.filter{f->
      (featureCategory=="All"||f.category==featureCategory)&&
      (featureSearch.isBlank()||f.title.contains(featureSearch,true)||f.category.contains(featureSearch,true))
     }
     item{Intro("Feature Lab","Choose the capabilities you want in your EONIS roadmap.","300 features · ${selectedFeatureIds.size} selected")}
     item{Panel{
      Text("YOUR FEATURE SET",fontSize=9.sp,letterSpacing=1.5.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
      Text("${selectedFeatureIds.size} / 300 selected",fontSize=28.sp,fontWeight=FontWeight.SemiBold)
      LinearProgressIndicator(progress={selectedFeatureIds.size/300f},modifier=Modifier.fillMaxWidth().height(6.dp),color=MaterialTheme.colorScheme.primary)
      Text("Selections save on this device. Selecting a feature adds it to your requested build list; it does not mean that feature is already implemented.",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
       TextButton(onClick={selectedFeatureIds=FeatureCatalogStore.setAll(context,visibleFeatures.map{it.id},true)}){Text("Select shown")}
       TextButton(onClick={selectedFeatureIds=FeatureCatalogStore.setAll(context,visibleFeatures.map{it.id},false)}){Text("Clear shown")}
      }
     }}
     item{OutlinedTextField(featureSearch,{featureSearch=it},modifier=Modifier.fillMaxWidth(),singleLine=true,leadingIcon={Icon(Icons.Filled.Search,null)},placeholder={Text("Search 300 features")})}
     item{Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
      FeatureCatalog.categories.forEach{category->FilterChip(selected=featureCategory==category,onClick={featureCategory=category},label={Text(category,fontSize=10.sp)})}
     }}
     items(visibleFeatures,key={it.id}){feature->
      FeatureChoiceCard(feature,feature.id in selectedFeatureIds){enabled->
       selectedFeatureIds=FeatureCatalogStore.setSelected(context,feature.id,enabled)
      }
     }
     if(visibleFeatures.isEmpty())item{EmptyPanel("No matching features","Try another search or category.")}
    }
    "Settings"->{
     item{Intro("Settings","Your profile, preferences and data controls.","Make EONIS yours")}
     item{SectionTitle("PROFILE","Your EONIS identity")}
     item{OutlinedTextField(profileName,{profileName=it;LocalData.setProfile(context,it)},modifier=Modifier.fillMaxWidth(),label={Text("Display name")},singleLine=true)}
     item{SectionTitle("APPEARANCE","Copper Horizon")}
     item{SettingPanel("Dark appearance","Switch between warm ivory and deep navy surfaces",dark,setDark)}
     item{InfoPanel(Icons.Filled.Palette,"Copper Horizon","Copper · amber · olive · ivory","The selected identity is applied throughout the native app.")}
     item{SectionTitle("ACCOUNT & SYNC","Supabase cloud account")}
     item{CloudAccountPanel(context){refresh++}}
     item{SectionTitle("REMINDERS & DATA","Keep control of your data")}
     item{InfoPanel(Icons.Filled.NotificationsActive,"Trip tracking","Permission-based","Location tracking starts only after you explicitly start a trip. Stop it here at any time.")}
    }
   }
  }
 }}
 if(showTask)EntryDialog("New task","Task title",taskTitle,{taskTitle=it},{showTask=false},{if(taskTitle.isNotBlank()){LocalData.saveTasks(context,tasks+TaskItem(key(),taskTitle.trim(),false,"Medium","", "Personal",System.currentTimeMillis()));refresh++};taskTitle="";showTask=false})
 if(showEvent)EntryDialog("New calendar event","Event title",eventTitle,{eventTitle=it},{showEvent=false},{if(eventTitle.isNotBlank()){LocalData.saveEvents(context,events+CalendarItem(key(),eventTitle.trim(),"",System.currentTimeMillis()));refresh++};eventTitle="";showEvent=false})
 if(showNote)EntryDialog("New note","Note title",noteTitle,{noteTitle=it},{showNote=false},{if(noteTitle.isNotBlank()){LocalData.saveNotes(context,notes+NoteItem(key(),noteTitle.trim(),"",System.currentTimeMillis()));refresh++};noteTitle="";showNote=false})
 if(showSpend)AlertDialog(onDismissRequest={showSpend=false},title={Text("Add expense")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(spendTitle,{spendTitle=it},label={Text("Description")});OutlinedTextField(spendAmount,{spendAmount=it},label={Text("Amount (₹)")});Row{listOf("Food","Toll","Parking","Other").forEach{FilterChip(selected=spendCategory==it,onClick={spendCategory=it},label={Text(it)})}}}},confirmButton={TextButton(onClick={val n=spendAmount.toDoubleOrNull();if(spendTitle.isNotBlank()&&n!=null&&n>=0){LocalData.addSpend(context,SpendLog(spendTitle,n,spendCategory,System.currentTimeMillis()));refresh++};showSpend=false;spendTitle="";spendAmount=""}){Text("Save")}},dismissButton={TextButton(onClick={showSpend=false}){Text("Cancel")}})
 if(showFuel)AlertDialog(onDismissRequest={showFuel=false},title={Text("Log fuel stop")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(odo,{odo=it},label={Text("Odometer (km)")});OutlinedTextField(litres,{litres=it},label={Text("Fuel added (litres)")});OutlinedTextField(fuelCost,{fuelCost=it},label={Text("Total paid (₹)")});Row(verticalAlignment=Alignment.CenterVertically){Checkbox(full,{full=it});Text("Full tank")}}},confirmButton={TextButton(onClick={val a=odo.toDoubleOrNull();val b=litres.toDoubleOrNull();val c=fuelCost.toDoubleOrNull();if(a!=null&&b!=null&&c!=null&&a>=0&&b>0&&c>=0){LocalData.addFuel(context,FuelLog(a,b,c,full,System.currentTimeMillis()));refresh++};showFuel=false;odo="";litres="";fuelCost=""}){Text("Save fuel")}},dismissButton={TextButton(onClick={showFuel=false}){Text("Cancel")}})
 if(showPlace)AlertDialog(onDismissRequest={showPlace=false},title={Text("Save a place")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(placeTitle,{placeTitle=it},label={Text("Place name")});OutlinedTextField(placeLat,{placeLat=it},label={Text("Latitude")});OutlinedTextField(placeLon,{placeLon=it},label={Text("Longitude")});Row{listOf("Fuel","Food").forEach{FilterChip(selected=placeKind==it,onClick={placeKind=it},label={Text(it)})}}}},confirmButton={TextButton(onClick={val a=placeLat.toDoubleOrNull();val b=placeLon.toDoubleOrNull();if(placeTitle.isNotBlank()&&a!=null&&b!=null&&a in -90.0..90.0&&b in -180.0..180.0){LocalData.addPlace(context,SavedPlace(placeTitle,a,b,placeKind));refresh++};showPlace=false}){Text("Save place")}},dismissButton={TextButton(onClick={showPlace=false}){Text("Cancel")}})
 if(showLedger)AlertDialog(onDismissRequest={showLedger=false},title={Text("Create accounting event")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){OutlinedTextField(ledgerName,{ledgerName=it},label={Text("Event name")});Row{listOf("Daily","Travel","Custom").forEach{FilterChip(selected=ledgerKind==it,onClick={ledgerKind=it},label={Text(it)})}};OutlinedTextField(ledgerOpening,{ledgerOpening=it},label={Text("Opening balance (₹)")})}},confirmButton={TextButton(onClick={val n=ledgerOpening.toDoubleOrNull();if(ledgerName.isNotBlank()&&n!=null&&n>=0){val e=LedgerEvent(key(),ledgerName,ledgerKind,n,System.currentTimeMillis());LocalData.saveLedgerEvents(context,ledgers+e);selectedLedger=e.id;refresh++};showLedger=false}){Text("Create")}},dismissButton={TextButton(onClick={showLedger=false}){Text("Cancel")}})
 if(showEntry&&selected!=null)AlertDialog(onDismissRequest={showEntry=false},title={Text("Add transaction")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){Row{listOf("expense","income").forEach{FilterChip(selected=entryKind==it,onClick={entryKind=it},label={Text(it.replaceFirstChar{c->c.uppercase()})})}};OutlinedTextField(entryAmount,{entryAmount=it},label={Text("Amount (₹)")});OutlinedTextField(entryTitle,{entryTitle=it},label={Text("Description")});Row{listOf("Fuel","Food","Parking","Toll","Other").forEach{FilterChip(selected=entryCategory==it,onClick={entryCategory=it},label={Text(it)})}};Row{listOf("Cash","UPI","Card").forEach{FilterChip(selected=entryPayment==it,onClick={entryPayment=it},label={Text(it)})}}}},confirmButton={TextButton(onClick={val n=entryAmount.toDoubleOrNull();if(n!=null&&n>0&&entryTitle.isNotBlank()){LocalData.saveLedgerEntries(context,entries+LedgerEntry(key(),selected.id,entryTitle,n,entryKind,entryCategory,entryPayment,System.currentTimeMillis()));refresh++};showEntry=false;entryTitle="";entryAmount=""}){Text("Save transaction")}},dismissButton={TextButton(onClick={showEntry=false}){Text("Cancel")}})
 voiceDraft?.let{x->AlertDialog(onDismissRequest={voiceDraft=null},title={Text("Review voice expense")},text={Text(cash(x.amount)+" · "+x.category+"\nSave this expense?")},confirmButton={TextButton(onClick={LocalData.addSpend(context,x);voiceDraft=null;refresh++}){Text("Confirm and save")}},dismissButton={TextButton(onClick={voiceDraft=null}){Text("Discard")}})}
}

@Composable private fun Intro(title:String,subtitle:String,meta:String){Column(verticalArrangement=Arrangement.spacedBy(5.dp)){Text(title,fontSize=29.sp,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onBackground);Text(subtitle,fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(meta.uppercase(),fontSize=9.sp,letterSpacing=1.4.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)}}
@Composable private fun SectionTitle(title:String,subtitle:String){Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Text(title,fontSize=17.sp,fontWeight=FontWeight.SemiBold);Text(subtitle,fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit){Card(shape=RoundedCornerShape(19.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),elevation=CardDefaults.cardElevation(1.dp)){Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}}
@Composable private fun ProgressPanel(done:Int,total:Int){val pct=if(total==0)0 else done*100/total;Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("YOUR MOMENTUM",fontSize=9.sp,letterSpacing=1.6.sp,color=Copper,fontWeight=FontWeight.Bold);Text("$pct%",fontSize=35.sp,fontWeight=FontWeight.Medium)};Icon(Icons.Filled.AutoAwesome,null,tint=MaterialTheme.colorScheme.tertiary,modifier=Modifier.size(30.dp))};LinearProgressIndicator(progress={if(total==0)0f else done.toFloat()/total},modifier=Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),color=Copper,trackColor=MaterialTheme.colorScheme.surfaceVariant);Text("$done of $total tasks completed",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
@Composable private fun Metric(label:String,value:String,icon:ImageVector,modifier:Modifier=Modifier){Card(modifier,shape=RoundedCornerShape(17.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Icon(icon,null,tint=Copper);Text(label,fontSize=9.sp,letterSpacing=1.2.sp,color=Muted,fontWeight=FontWeight.Bold);Text(value,fontSize=19.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)}}}
@Composable private fun TripPanel(km:Double,active:Boolean,start:()->Unit,stop:()->Unit){Panel{Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Filled.DirectionsCar,null,tint=Copper);Text("  LIVE JOURNEY",fontSize=9.sp,letterSpacing=1.5.sp,color=Copper,fontWeight=FontWeight.Bold)};Text("Trip distance",fontSize=12.sp,color=Muted);Text("%.1f km".format(Locale.US,km),fontSize=34.sp,fontWeight=FontWeight.Medium);Text(if(active)"Trip tracking is active" else "Trip tracking is paused",fontSize=11.sp,color=Muted);Button(onClick=if(active)stop else start,shape=RoundedCornerShape(12.dp)){Text(if(active)"Stop tracking" else "Start trip tracking")}}}
@Composable private fun EmptyPanel(title:String,description:String){Panel{Box(Modifier.fillMaxWidth().padding(vertical=9.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){Icon(Icons.Filled.Spa,null,tint=MaterialTheme.colorScheme.tertiary,modifier=Modifier.size(25.dp));Text(title,fontWeight=FontWeight.SemiBold);Text(description,fontSize=12.sp,color=Muted)}}}}
@Composable private fun PairRow(title:String,value:String,icon:ImageVector){Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface,RoundedCornerShape(13.dp)).padding(13.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Copper);Text(title,Modifier.weight(1f).padding(horizontal=10.dp),fontSize=12.sp);Text(value,fontSize=12.sp,fontWeight=FontWeight.SemiBold)}}
@Composable private fun TaskCard(t:TaskItem,toggle:()->Unit,delete:()->Unit){Panel{Row(verticalAlignment=Alignment.CenterVertically){Checkbox(t.done,{toggle()});Column(Modifier.weight(1f)){Text(t.title,fontWeight=FontWeight.SemiBold);Text(t.priority+" priority · "+t.category,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};TextButton(onClick=delete,modifier=Modifier.heightIn(min=48.dp)){Text("Delete",color=MaterialTheme.colorScheme.error)}}}}
@Composable private fun InfoPanel(icon:ImageVector,title:String,value:String,description:String){Panel{Row(verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Copper);Column(Modifier.weight(1f).padding(start=10.dp)){Text(title,fontSize=12.sp,color=Muted);Text(value,fontSize=17.sp,fontWeight=FontWeight.SemiBold)}};Text(description,fontSize=11.sp,color=Muted)}}
@Composable private fun TimelineItem(time:Long,title:String,detail:String){Row(verticalAlignment=Alignment.Top){Column(horizontalAlignment=Alignment.CenterHorizontally){Box(Modifier.size(10.dp).clip(CircleShape).background(Copper));Box(Modifier.width(1.dp).height(54.dp).background(MaterialTheme.colorScheme.outline))};Column(Modifier.padding(start=12.dp,bottom=12.dp)){Text(date(time,"EEE, d MMM · h:mm a"),fontSize=10.sp,color=Copper);Text(title,fontWeight=FontWeight.SemiBold,fontSize=13.sp);Text(detail,fontSize=12.sp,color=Muted)}}}
@Composable private fun PlannerPanel(title:String,description:String,blocks:List<String>){Panel{Text(title,fontSize=18.sp,fontWeight=FontWeight.SemiBold);Text(description,fontSize=12.sp,color=Muted);blocks.forEachIndexed{i,b->Row(verticalAlignment=Alignment.CenterVertically){Text((i+1).toString().padStart(2,'0'),fontSize=10.sp,color=Copper,fontWeight=FontWeight.Bold);Text(b,Modifier.padding(start=10.dp),fontSize=12.sp)}}}}
@Composable private fun NoteEditor(n:NoteItem,save:(NoteItem)->Unit,delete:()->Unit){var title by remember(n.id){mutableStateOf(n.title)};var body by remember(n.id){mutableStateOf(n.body)};Panel{Row(verticalAlignment=Alignment.CenterVertically){TextField(title,{title=it;save(n.copy(title=it,updatedAt=System.currentTimeMillis()))},modifier=Modifier.weight(1f),singleLine=true,placeholder={Text("Note title")},colors=TextFieldDefaults.colors(focusedContainerColor=Color.Transparent,unfocusedContainerColor=Color.Transparent));IconButton(onClick=delete){Icon(Icons.Filled.DeleteOutline,null)}};OutlinedTextField(body,{body=it;save(n.copy(body=it,updatedAt=System.currentTimeMillis()))},modifier=Modifier.fillMaxWidth(),minLines=2,placeholder={Text("Start writing…")});Text(date(n.time),fontSize=9.sp,color=Muted)}}
@Composable private fun LedgerCard(e:LedgerEvent,selected:Boolean,onClick:()->Unit){Card(onClick=onClick,shape=RoundedCornerShape(15.dp),colors=CardDefaults.cardColors(containerColor=if(selected)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)){Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(e.kind.uppercase(),fontSize=9.sp,letterSpacing=1.2.sp,color=Copper);Text(e.name,fontWeight=FontWeight.SemiBold,color=MaterialTheme.colorScheme.onSurface);Text(date(e.date),fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};Icon(Icons.Filled.ChevronRight,null)}}}
@Composable private fun BalancePanel(name:String,balance:Double,opening:Double,income:Double,expense:Double){Panel{Text(name.uppercase(),fontSize=9.sp,letterSpacing=1.3.sp,color=Copper);Text("Current balance",fontSize=11.sp,color=Muted);Text(cash(balance),fontSize=31.sp,fontWeight=FontWeight.SemiBold);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Column(Modifier.weight(1f)){Text("OPENING",fontSize=9.sp,color=Muted);Text(cash(opening),fontSize=11.sp,fontWeight=FontWeight.SemiBold)};Column(Modifier.weight(1f)){Text("INCOME",fontSize=9.sp,color=Olive);Text(cash(income),fontSize=11.sp,fontWeight=FontWeight.SemiBold)};Column(Modifier.weight(1f)){Text("EXPENSES",fontSize=9.sp,color=Copper);Text(cash(expense),fontSize=11.sp,fontWeight=FontWeight.SemiBold)}}}}
@Composable private fun SettingPanel(title:String,description:String,value:Boolean,onChange:(Boolean)->Unit){Panel{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.SemiBold);Text(description,fontSize=11.sp,color=Muted)};Switch(value,onChange)}}}
@Composable private fun EntryDialog(title:String,label:String,value:String,onValue:(String)->Unit,dismiss:()->Unit,save:()->Unit){AlertDialog(onDismissRequest=dismiss,title={Text(title)},text={OutlinedTextField(value,onValueChange=onValue,label={Text(label)},singleLine=true)},confirmButton={TextButton(onClick=save){Text("Save")}},dismissButton={TextButton(onClick=dismiss){Text("Cancel")}})}


@Composable
private fun CloudAccountPanel(context: Context, onSynced: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var signedEmail by remember { mutableStateOf(SupabaseBridge.signedInEmail(context).orEmpty()) }
    var message by remember { mutableStateOf(if (signedEmail.isBlank()) "Sign in with the same EONIS account used on the web app." else "Connected as " + signedEmail) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Cloud, null, tint = Copper)
            Text("  EONIS CLOUD", fontSize = 10.sp, letterSpacing = 1.4.sp, color = Copper, fontWeight = FontWeight.Bold)
        }
        if (signedEmail.isBlank()) {
            OutlinedTextField(email, { email = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Email") })
            OutlinedTextField(password, { password = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Password") }, visualTransformation = PasswordVisualTransformation())
            Button(onClick = {
                scope.launch {
                    busy = true
                    message = "Signing in and syncing your EONIS data…"
                    try {
                        message = SupabaseBridge.signIn(context, email, password)
                        signedEmail = SupabaseBridge.signedInEmail(context).orEmpty()
                        message = SupabaseBridge.sync(context)
                        password = ""
                        onSynced()
                    } catch (error: Exception) {
                        message = error.message ?: "Could not connect to Supabase."
                    } finally { busy = false }
                }
            }, enabled = !busy && email.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Connecting…" else "Sign in and sync")
            }
        } else {
            Text("Signed in as " + signedEmail, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Button(onClick = {
                scope.launch {
                    busy = true
                    message = "Syncing your EONIS workspace…"
                    try {
                        message = SupabaseBridge.sync(context)
                        onSynced()
                    } catch (error: Exception) {
                        message = error.message ?: "Cloud sync failed."
                    } finally { busy = false }
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Syncing…" else "Sync now")
            }
            TextButton(onClick = {
                scope.launch {
                    busy = true
                    runCatching { SupabaseBridge.signOut(context) }
                    signedEmail = ""
                    message = "Signed out. Your locally saved EONIS data remains on this device."
                    busy = false
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
        }
        Text(message, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Your saved session is encrypted with Android Keystore. Cloud access uses your Supabase account and row-level security.", fontSize = 10.sp, color = Muted)
    }
}

@Composable private fun FeatureChoiceCard(feature:EonisFeature,selected:Boolean,onChange:(Boolean)->Unit){
 Panel {
  Row(verticalAlignment=Alignment.CenterVertically){
   Checkbox(checked=selected,onCheckedChange=onChange)
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
    Text(feature.title,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
    Text(feature.category,fontSize=9.sp,letterSpacing=0.8.sp,color=MaterialTheme.colorScheme.primary)
    Text(feature.description,fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   Text(if(selected)"Selected" else "Proposed",fontSize=9.sp,color=if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}
