package com.eonis.travel

import android.content.Context
import org.json.JSONArray

data class EonisFeature(val id: String, val category: String, val title: String, val description: String)

object FeatureCatalog {
    val categories = listOf("All", "Home & Dashboard", "Tasks & Focus", "Calendar & Time", "Trips & Journeys", "Vehicle & Fuel", "Expenses & Accounting", "Places & Stop Intelligence", "Insights & Analytics", "Notes & Personal Records", "Automation & Connectivity")
    val features: List<EonisFeature> = buildList {
        listOf(
            "Customisable home dashboard",
            "At-a-glance daily overview",
            "Upcoming commitments panel",
            "Daily priorities panel",
            "Quick capture widget",
            "Pinned dashboard cards",
            "Reorder dashboard sections",
            "Hide unused dashboard cards",
            "Multiple dashboard layouts",
            "Morning briefing",
            "Evening wrap-up",
            "Daily completion score",
            "Weekly momentum summary",
            "Personal status message",
            "Favourite shortcuts",
            "Recent activity feed",
            "Cross-module global search",
            "Universal quick-add button",
            "Dashboard data refresh",
            "Offline dashboard mode",
            "Compact dashboard density",
            "Large-text dashboard mode",
            "Home screen widgets",
            "Notification centre",
            "Contextual suggestions",
            "Daily highlights",
            "Upcoming birthdays panel",
            "Important dates panel",
            "Recently opened items",
            "Dashboard backup and restore"
        ).forEachIndexed { index, title ->
            val id = "1-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Home & Dashboard", title, "Home & Dashboard module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Task lists and projects",
            "Task subtasks",
            "Task dependencies",
            "Task priorities",
            "Task due dates",
            "Task reminders",
            "Recurring tasks",
            "Task labels and tags",
            "Task categories",
            "Task attachments",
            "Task notes and descriptions",
            "Task checklist templates",
            "Task progress tracking",
            "Kanban task board",
            "Task list sorting",
            "Smart task filters",
            "Saved task views",
            "Bulk task editing",
            "Task archiving",
            "Completed task history",
            "Task delegation",
            "Task estimates",
            "Task time tracking",
            "Focus timer",
            "Pomodoro focus sessions",
            "Focus session history",
            "Distraction-free focus mode",
            "Daily task planning",
            "Task completion streaks",
            "Task export"
        ).forEachIndexed { index, title ->
            val id = "2-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Tasks & Focus", title, "Tasks & Focus module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Month calendar view",
            "Week calendar view",
            "Day agenda view",
            "Agenda timeline",
            "All-day events",
            "Timed appointments",
            "Recurring calendar events",
            "Event reminders",
            "Multiple calendars",
            "Calendar colour labels",
            "Event categories",
            "Event locations",
            "Travel time buffers",
            "Event attachments",
            "Event notes",
            "Birthday reminders",
            "Anniversary reminders",
            "Holiday calendar",
            "Calendar search",
            "Calendar filters",
            "Drag-to-reschedule events",
            "Conflict detection",
            "Availability overview",
            "Time-zone aware events",
            "Calendar import",
            "Calendar export",
            "Daily schedule overview",
            "Weekly schedule summary",
            "Calendar backup",
            "Calendar sync status"
        ).forEachIndexed { index, title ->
            val id = "3-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Calendar & Time", title, "Calendar & Time module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Start and stop trip tracking",
            "Automatic trip distance totals",
            "Trip history",
            "Trip timeline",
            "Trip purpose labels",
            "Personal and business trip types",
            "Trip start and end odometer",
            "Trip notes",
            "Trip photo attachments",
            "Trip expense linking",
            "Trip fuel log linking",
            "Trip route history (view only)",
            "Trip duration tracking",
            "Trip average speed summary",
            "Trip distance correction",
            "Trip pause and resume",
            "Trip export",
            "Monthly travel summary",
            "Yearly travel summary",
            "Trip privacy controls",
            "Manual trip entry",
            "Saved trip templates",
            "Frequent journey detection",
            "Trip comparison",
            "Trip cost summary",
            "Trip companion dashboard",
            "Passenger-side trip notes",
            "Trip arrival timestamp",
            "Trip data backup",
            "Trip sharing export"
        ).forEachIndexed { index, title ->
            val id = "4-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Trips & Journeys", title, "Trips & Journeys module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Multiple vehicle profiles",
            "Vehicle nickname and details",
            "Vehicle registration reminder",
            "Vehicle service reminders",
            "Vehicle insurance reminders",
            "Vehicle document vault",
            "Odometer history",
            "Fuel fill-up log",
            "Full-tank fill-up tracking",
            "Fuel quantity tracking",
            "Fuel price per litre",
            "Fuel station notes",
            "Fuel receipt attachment",
            "Fuel economy calculation",
            "Full-to-full mileage calculation",
            "Mileage trend chart",
            "Fuel cost per kilometre",
            "Fuel spend summary",
            "Fuel efficiency comparison",
            "Fuel type selection",
            "Fuel tank capacity record",
            "Fuel range estimate (manual)",
            "Vehicle maintenance log",
            "Tyre rotation reminders",
            "Battery health notes",
            "Vehicle issue log",
            "Vehicle service history",
            "Vehicle expense history",
            "Vehicle profile export",
            "Vehicle data backup"
        ).forEachIndexed { index, title ->
            val id = "5-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Vehicle & Fuel", title, "Vehicle & Fuel module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Quick expense capture",
            "Voice expense capture",
            "Expense categories",
            "Custom expense categories",
            "Income recording",
            "Cash transaction method",
            "UPI transaction method",
            "Card transaction method",
            "Receipt attachments",
            "Expense notes",
            "Recurring expenses",
            "Budget limits by category",
            "Monthly budget overview",
            "Travel expense grouping",
            "Trip-linked expenses",
            "Fuel expense linking",
            "Parking expense logging",
            "Toll expense logging",
            "Food expense logging",
            "Shared trip expense ledger",
            "Event-based ledgers",
            "Opening balance tracking",
            "Income and expense totals",
            "Current balance calculation",
            "Transaction search",
            "Transaction filters",
            "Monthly expense reports",
            "Yearly expense reports",
            "CSV expense export",
            "Accounting backup and restore"
        ).forEachIndexed { index, title ->
            val id = "6-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Expenses & Accounting", title, "Expenses & Accounting module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Saved fuel stations",
            "Saved parking locations",
            "Saved food stops",
            "Saved rest stops",
            "Saved custom places",
            "Place coordinates",
            "Place notes",
            "Place categories",
            "Nearby saved-place detection",
            "Stopped-at-place prompt",
            "Fuel-stop arrival prompt",
            "Parking-stop arrival prompt",
            "Configurable stop dwell time",
            "Configurable arrival radius",
            "Arrival prompt cooldown",
            "Quiet hours for prompts",
            "Prompt only while stationary",
            "Manual arrival confirmation",
            "Dismiss arrival prompt",
            "Log fuel from arrival prompt",
            "Log expense from arrival prompt",
            "Saved-place search",
            "Saved-place favourites",
            "Place visit history",
            "Place visit timestamps",
            "Place distance summary",
            "Import saved places",
            "Export saved places",
            "Place privacy controls",
            "Delete individual place records"
        ).forEachIndexed { index, title ->
            val id = "7-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Places & Stop Intelligence", title, "Places & Stop Intelligence module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Daily activity summary",
            "Weekly activity summary",
            "Monthly activity summary",
            "Yearly activity summary",
            "Task completion trends",
            "Task priority breakdown",
            "Focus time trends",
            "Calendar time allocation",
            "Busy-day detection",
            "Free-time overview",
            "Travel distance trends",
            "Travel duration trends",
            "Mileage trends",
            "Fuel cost trends",
            "Fuel efficiency trends",
            "Expense category breakdown",
            "Monthly spending trends",
            "Income versus expense chart",
            "Budget progress indicators",
            "Trip cost comparisons",
            "Vehicle running cost estimate",
            "Personal productivity insights",
            "Custom date-range reports",
            "Custom report filters",
            "Dashboard metric selection",
            "Insight detail drill-down",
            "Anomaly highlights",
            "Data quality warnings",
            "Report export",
            "Analytics privacy controls"
        ).forEachIndexed { index, title ->
            val id = "8-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Insights & Analytics", title, "Insights & Analytics module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Quick notes",
            "Rich text note editor",
            "Note folders",
            "Note categories",
            "Note tags",
            "Pinned notes",
            "Favourite notes",
            "Note search",
            "Note attachments",
            "Voice note capture",
            "Checklist notes",
            "Meeting notes template",
            "Travel notes template",
            "Vehicle notes template",
            "Expense notes template",
            "Note revision timestamps",
            "Note archive",
            "Note restore",
            "Note export",
            "Note backup",
            "Personal reference library",
            "Saved links",
            "Link descriptions",
            "Document metadata records",
            "Important information cards",
            "Private notes lock",
            "Local-only notes option",
            "Notes sync status",
            "Notes bulk organisation",
            "Notes import"
        ).forEachIndexed { index, title ->
            val id = "9-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Notes & Personal Records", title, "Notes & Personal Records module · selection saved locally; implementation tracked separately."))
        }
        listOf(
            "Feature selection catalogue",
            "Feature implementation status tracker",
            "Customisable feature modules",
            "In-app notification preferences",
            "Reminder scheduling",
            "Quiet hours scheduler",
            "Location permission controls",
            "Background tracking controls",
            "Manual data refresh",
            "Automatic local backup",
            "Cloud account sign-in",
            "Supabase task sync",
            "Supabase calendar sync",
            "Supabase notes sync",
            "Supabase accounting sync",
            "Sync status dashboard",
            "Sync conflict review",
            "Offline-first operation",
            "Connectivity status indicator",
            "Android Auto fuel-stop browser",
            "Android Auto saved-place list",
            "Android Auto trip summary",
            "Android Auto parked-phone handoff",
            "Android Auto-compatible POI templates",
            "Android Auto host compatibility check",
            "Android notification actions",
            "Share trip summary",
            "Share expense report",
            "JSON data import",
            "JSON data export"
        ).forEachIndexed { index, title ->
            val id = "10-" + (index + 1).toString().padStart(2, '0')
            add(EonisFeature(id, "Automation & Connectivity", title, "Automation & Connectivity module · selection saved locally; implementation tracked separately."))
        }
    }.also { require(it.size == 300) { "EONIS catalogue must contain exactly 300 features." } }
}

object FeatureCatalogStore {
    private const val PREFS = "eonis_feature_catalog_v1"
    private const val KEY = "selected_ids"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun selected(context: Context): Set<String> = runCatching {
        val values = JSONArray(prefs(context).getString(KEY, "[]"))
        (0 until values.length()).map { values.getString(it) }.toSet()
    }.getOrDefault(emptySet())
    fun setSelected(context: Context, id: String, enabled: Boolean): Set<String> {
        val next = selected(context).toMutableSet().apply { if (enabled) add(id) else remove(id) }
        prefs(context).edit().putString(KEY, JSONArray(next.sorted()).toString()).apply()
        return next
    }
    fun setAll(context: Context, ids: Collection<String>, enabled: Boolean): Set<String> {
        val next = selected(context).toMutableSet().apply { if (enabled) addAll(ids) else removeAll(ids.toSet()) }
        prefs(context).edit().putString(KEY, JSONArray(next.sorted()).toString()).apply()
        return next
    }
}
