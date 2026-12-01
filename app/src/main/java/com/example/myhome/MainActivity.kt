package com.example.myhome

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    // ---------- Data Models ----------

    data class Task(
        val id: String = UUID.randomUUID().toString(),
        var text: String,
        var done: Boolean = false,
        var dueTime: Long? = null,
        val createdAt: Long = System.currentTimeMillis(),
    )

    data class Note(
        val id: String = UUID.randomUUID().toString(),
        var content: String,
        var updatedAt: Long = System.currentTimeMillis(),
    ) {
        val title: String
            get() {
                val clean = content.trim()
                if (clean.isEmpty()) return "Untitled Note"
                val firstLine = clean.lines().firstOrNull { it.isNotBlank() }?.trim() ?: "Untitled Note"
                return if (firstLine.length > 35) firstLine.take(35).trimEnd() + "..." else firstLine
            }

        val snippet: String
            get() {
                val clean = content.trim()
                if (clean.isEmpty()) return ""
                val lines = clean.lines().filter { it.isNotBlank() }
                return if (lines.size > 1) {
                    val rest = lines.drop(1).joinToString(" ").trim()
                    if (rest.length > 60) rest.take(60).trimEnd() + "..." else rest
                } else {
                    val firstLine = lines.first()
                    if (firstLine.length > 35) {
                        val rest = firstLine.substring(35).trim()
                        if (rest.length > 60) rest.take(60).trimEnd() + "..." else rest
                    } else ""
                }
            }
    }

    private val tasks = mutableListOf<Task>()
    private val notes = mutableListOf<Note>()
    private var editingNoteId: String? = null
    private var selectedTaskDueTime: Long? = null

    // ---------- UI Views ----------

    private lateinit var homeScreen: View
    private lateinit var todoScreen: View
    private lateinit var notesScreen: View
    private lateinit var editorScreen: View

    private lateinit var btnThemeToggle: ImageButton
    private lateinit var cardWeather: MaterialCardView
    private lateinit var tvWeather: TextView
    private lateinit var tvWeatherCity: TextView
    private lateinit var cardTodo: MaterialCardView
    private lateinit var cardNotes: MaterialCardView
    private lateinit var tvTodoBadge: TextView
    private lateinit var tvTodoContent: TextView
    private lateinit var tvNotesBadge: TextView
    private lateinit var tvNotesContent: TextView
    private lateinit var tvGoogleLogo: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnSearch: View

    private lateinit var btnBackTodo: ImageButton
    private lateinit var etTask: EditText
    private lateinit var btnSetTaskTime: ImageButton
    private lateinit var btnAddTask: MaterialButton
    private lateinit var tvTaskTimeBadge: TextView
    private lateinit var todoList: LinearLayout
    private lateinit var btnClearDone: MaterialButton
    private lateinit var tvEmptyTodo: TextView

    private lateinit var btnBackNotes: ImageButton
    private lateinit var btnNewNote: MaterialButton
    private lateinit var notesList: LinearLayout
    private lateinit var tvEmptyNotes: TextView

    private lateinit var btnBackEditor: ImageButton
    private lateinit var tvEditorTitle: TextView
    private lateinit var btnDeleteNote: ImageButton
    private lateinit var btnSaveNote: MaterialButton
    private lateinit var etNote: EditText

    // ---------- Activity Lifecycle ----------

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        createNotificationChannel()
        loadData()
        setupListeners()
        setupBackNavigation()

        updateThemeIcon()
        loadWeather()
        checkNotificationPermission()
        show(homeScreen)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "todo_reminders_channel"
            val channel = NotificationChannel(
                channelId,
                "Task Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Reminders for To-do tasks"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    // ---------- Theme & Branding ----------

    private fun applySavedTheme() {
        val themeMode = prefs.getString("theme_mode", "dark") ?: "dark"
        if (themeMode == "light") {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    private fun updateThemeIcon() {
        val themeMode = prefs.getString("theme_mode", "dark") ?: "dark"
        if (themeMode == "light") {
            btnThemeToggle.setImageResource(R.drawable.ic_moon)
        } else {
            btnThemeToggle.setImageResource(R.drawable.ic_sun)
        }
    }

    private fun toggleTheme() {
        val currentMode = prefs.getString("theme_mode", "dark") ?: "dark"
        val newMode = if (currentMode == "dark") "light" else "dark"
        prefs.edit().putString("theme_mode", newMode).apply()

        if (newMode == "light") {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }

    // Applies Google's official 4-color branding to the "Google" logo TextView
    private fun applyGoogleLogoColors() {
        val spannable = SpannableString("Google")
        val colors = intArrayOf(
            0xFF4285F4.toInt(), // G - Blue
            0xFFEA4335.toInt(), // o - Red
            0xFFFBBC05.toInt(), // o - Yellow
            0xFF4285F4.toInt(), // g - Blue
            0xFF34A853.toInt(), // l - Green
            0xFFEA4335.toInt()  // e - Red
        )
        for (i in 0 until 6) {
            spannable.setSpan(
                ForegroundColorSpan(colors[i]),
                i,
                i + 1,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        tvGoogleLogo.text = spannable
    }

    // ---------- UI Initialization & Listeners ----------

    private fun initViews() {
        homeScreen = findViewById(R.id.homeScreen)
        todoScreen = findViewById(R.id.todoScreen)
        notesScreen = findViewById(R.id.notesScreen)
        editorScreen = findViewById(R.id.editorScreen)

        // Home
        btnThemeToggle = findViewById(R.id.btnTheme)
        cardWeather = findViewById(R.id.cardWeather)
        tvWeather = findViewById(R.id.tvTemp)
        tvWeatherCity = findViewById(R.id.tvCity)
        cardTodo = findViewById(R.id.cardTodo)
        cardNotes = findViewById(R.id.cardNotes)
        tvTodoBadge = findViewById(R.id.tvTodoBadge)
        tvTodoContent = findViewById(R.id.tvTodoText)
        tvNotesBadge = findViewById(R.id.tvNotesBadge)
        tvNotesContent = findViewById(R.id.tvNotesText)
        tvGoogleLogo = findViewById(R.id.tvGoogleLogo)
        etSearch = findViewById(R.id.etSearch)
        btnSearch = findViewById(R.id.btnSearch)

        applyGoogleLogoColors()

        // To-do
        btnBackTodo = todoScreen.findViewById(R.id.btnBack)
        etTask = todoScreen.findViewById(R.id.etTask)
        btnSetTaskTime = todoScreen.findViewById(R.id.btnTime)
        btnAddTask = todoScreen.findViewById(R.id.btnAdd)
        tvTaskTimeBadge = todoScreen.findViewById(R.id.tvTimeBadge)
        todoList = todoScreen.findViewById(R.id.listTodo)
        btnClearDone = todoScreen.findViewById(R.id.btnClear)
        tvEmptyTodo = todoScreen.findViewById(R.id.tvEmpty)

        // Notes
        btnBackNotes = notesScreen.findViewById(R.id.btnBack)
        btnNewNote = notesScreen.findViewById(R.id.btnNew)
        notesList = notesScreen.findViewById(R.id.listNotes)
        tvEmptyNotes = notesScreen.findViewById(R.id.tvEmpty)

        // Editor
        btnBackEditor = editorScreen.findViewById(R.id.btnBack)
        tvEditorTitle = editorScreen.findViewById(R.id.tvTitle)
        btnDeleteNote = editorScreen.findViewById(R.id.btnDelete)
        btnSaveNote = editorScreen.findViewById(R.id.btnSave)
        etNote = editorScreen.findViewById(R.id.etNote)
    }

    private fun setupListeners() {
        btnThemeToggle.setOnClickListener { toggleTheme() }

        cardWeather.setOnClickListener {
            tvWeatherCity.text = "Loading..."
            loadWeather()
        }

        cardTodo.setOnClickListener {
            renderTodos()
            show(todoScreen)
        }
        cardNotes.setOnClickListener {
            renderNotes()
            show(notesScreen)
        }

        // Trigger Google search on button click or IME search key
        btnSearch.setOnClickListener { performSearch() }
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                performSearch()
                true
            } else false
        }

        btnBackTodo.setOnClickListener { show(homeScreen) }
        btnSetTaskTime.setOnClickListener { showDateTimePicker() }
        btnAddTask.setOnClickListener { addTask() }
        etTask.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                addTask()
                true
            } else false
        }
        btnClearDone.setOnClickListener {
            val doneTasks = tasks.filter { it.done }
            doneTasks.forEach { cancelTaskNotification(it) }
            tasks.removeAll { it.done }
            if (doneTasks.isNotEmpty()) {
                saveTasks()
                renderTodos()
                Toast.makeText(this, "Cleared completed tasks", Toast.LENGTH_SHORT).show()
            }
        }

        btnBackNotes.setOnClickListener { show(homeScreen) }
        btnNewNote.setOnClickListener { openEditor(null) }

        btnBackEditor.setOnClickListener {
            saveCurrentNote()
            goToNotes()
        }
        btnSaveNote.setOnClickListener {
            saveCurrentNote()
            goToNotes()
        }
        btnDeleteNote.setOnClickListener {
            editingNoteId?.let { id ->
                notes.removeAll { it.id == id }
                saveNotes()
                Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show()
            }
            goToNotes()
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(enabled = true) {
                override fun handleOnBackPressed() {
                    when {
                        editorScreen.visibility == View.VISIBLE -> {
                            saveCurrentNote()
                            goToNotes()
                        }
                        todoScreen.visibility == View.VISIBLE || notesScreen.visibility == View.VISIBLE -> {
                            show(homeScreen)
                        }
                        else -> finish()
                    }
                }
            }
        )
    }

    // ---------- Date & Time Picker ----------

    private fun showDateTimePicker() {
        val calendar = Calendar.getInstance()
        selectedTaskDueTime?.let { calendar.timeInMillis = it }

        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar[Calendar.YEAR] = year
                calendar[Calendar.MONTH] = month
                calendar[Calendar.DAY_OF_MONTH] = dayOfMonth

                TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        calendar[Calendar.HOUR_OF_DAY] = hourOfDay
                        calendar[Calendar.MINUTE] = minute
                        calendar[Calendar.SECOND] = 0

                        selectedTaskDueTime = calendar.timeInMillis
                        updateTaskTimeBadge()
                    },
                    calendar[Calendar.HOUR_OF_DAY],
                    calendar[Calendar.MINUTE],
                    false
                ).show()
            },
            calendar[Calendar.YEAR],
            calendar[Calendar.MONTH],
            calendar[Calendar.DAY_OF_MONTH]
        ).show()
    }

    private fun updateTaskTimeBadge() {
        val dueTime = selectedTaskDueTime
        if (dueTime != null) {
            val format = SimpleDateFormat("E, MMM d • h:mm a", Locale.getDefault())
            tvTaskTimeBadge.text = "⏰ Reminder: 5m before & at ${format.format(Date(dueTime))}"
            tvTaskTimeBadge.visibility = View.VISIBLE
        } else {
            tvTaskTimeBadge.visibility = View.GONE
        }
    }

    // ---------- Screen Navigation ----------

    private fun show(screen: View) {
        hideKeyboard()
        homeScreen.visibility = View.GONE
        todoScreen.visibility = View.GONE
        notesScreen.visibility = View.GONE
        editorScreen.visibility = View.GONE

        screen.visibility = View.VISIBLE
        if (screen == homeScreen) {
            refreshHomeDashboard()
        }
    }

    private fun goToNotes() {
        renderNotes()
        show(notesScreen)
    }

    private fun hideKeyboard() {
        val currentFocusView = currentFocus ?: return
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(currentFocusView.windowToken, 0)
    }

    private fun refreshHomeDashboard() {
        val pendingTasks = tasks.filter { !it.done }
        tvTodoBadge.text = "${pendingTasks.size} left"
        tvTodoContent.text = if (pendingTasks.isEmpty()) {
            if (tasks.isEmpty()) "Nothing yet. Tap to add a task." else "All tasks completed! 🎉"
        } else {
            pendingTasks.take(3).joinToString("\n") { task ->
                val text = task.text.trim()
                val shortText = if (text.length > 30) text.take(30).trimEnd() + "..." else text
                "• $shortText"
            }
        }

        tvNotesBadge.text = "${notes.size} saved"
        tvNotesContent.text = if (notes.isEmpty()) {
            "No notes yet. Tap to write one."
        } else {
            notes.take(3).joinToString("\n") { note ->
                "• " + note.title
            }
        }
    }

    // ---------- To-do Tasks ----------

    private fun addTask() {
        val text = etTask.text.toString().trim()
        if (text.isEmpty()) {
            Toast.makeText(this, "Please enter a task", Toast.LENGTH_SHORT).show()
            return
        }

        val newTask = Task(
            text = text,
            dueTime = selectedTaskDueTime
        )

        tasks.add(0, newTask)
        scheduleTaskNotification(newTask)

        etTask.setText("")
        selectedTaskDueTime = null
        updateTaskTimeBadge()

        saveTasks()
        renderTodos()

        if (newTask.dueTime != null) {
            Toast.makeText(this, "Task & Reminder set!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Task added!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderTodos() {
        todoList.removeAllViews()
        if (tasks.isEmpty()) {
            tvEmptyTodo.visibility = View.VISIBLE
            return
        }
        tvEmptyTodo.visibility = View.GONE

        val timeFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        for (task in tasks) {
            val itemLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.task_item_bg)
                setPadding(32, 24, 24, 24)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 16
                }
            }

            val textContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val checkBox = CheckBox(this).apply {
                text = task.text
                textSize = 16f
                setTextColor(getColor(R.color.text_primary))
                isChecked = task.done
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                applyStrikethrough(task.done)

                setOnCheckedChangeListener { _, isChecked ->
                    task.done = isChecked
                    applyStrikethrough(isChecked)
                    if (isChecked) {
                        cancelTaskNotification(task)
                    } else if (task.dueTime != null) {
                        scheduleTaskNotification(task)
                    }
                    saveTasks()
                    refreshHomeDashboard()
                }
            }

            textContainer.addView(checkBox)

            if (task.dueTime != null) {
                val reminderTv = TextView(this).apply {
                    text = "⏰ 5m before & at ${timeFormat.format(Date(task.dueTime!!))}"
                    textSize = 12f
                    setTextColor(getColor(R.color.todo_title_color))
                    setPadding(64, 0, 0, 0)
                }
                textContainer.addView(reminderTv)
            }

            val deleteBtn = ImageButton(this).apply {
                setImageResource(R.drawable.ic_delete)
                setBackgroundResource(android.R.color.transparent)
                contentDescription = "Delete Task"
                setPadding(16, 16, 16, 16)
                setColorFilter(getColor(R.color.text_secondary))
                setOnClickListener {
                    cancelTaskNotification(task)
                    tasks.remove(task)
                    saveTasks()
                    renderTodos()
                }
            }

            itemLayout.addView(textContainer)
            itemLayout.addView(deleteBtn)
            todoList.addView(itemLayout)
        }
    }

    private fun CheckBox.applyStrikethrough(done: Boolean) {
        paintFlags = if (done) {
            paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        alpha = if (done) 0.5f else 1.0f
    }

    // ---------- Notification Scheduler ----------

    private fun scheduleTaskNotification(task: Task) {
        val dueTime = task.dueTime ?: return
        val alarmManager = (getSystemService(ALARM_SERVICE) as? AlarmManager) ?: return
        val now = System.currentTimeMillis()

        val baseCode = task.id.hashCode() and 0x7FFFFFFF

        // 1) 5 minutes before
        val fiveMinBefore = dueTime - (5 * 60 * 1000)
        if (fiveMinBefore > now) {
            val intent5m = Intent(this, TaskNotificationReceiver::class.java).apply {
                putExtra("TASK_ID", task.id)
                putExtra("TASK_TEXT", task.text)
                putExtra("IS_DUE_NOW", false)
            }
            val pendingIntent5m = PendingIntent.getBroadcast(
                this,
                baseCode,
                intent5m,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setAlarm(alarmManager, fiveMinBefore, pendingIntent5m)
        }

        // 2) Exact due time
        if (dueTime > now) {
            val intentDue = Intent(this, TaskNotificationReceiver::class.java).apply {
                putExtra("TASK_ID", task.id)
                putExtra("TASK_TEXT", task.text)
                putExtra("IS_DUE_NOW", true)
            }
            val pendingIntentDue = PendingIntent.getBroadcast(
                this,
                baseCode + 1,
                intentDue,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setAlarm(alarmManager, dueTime, pendingIntentDue)
        }
    }

    private fun setAlarm(alarmManager: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (_: Exception) {}
        }
    }

    private fun cancelTaskNotification(task: Task) {
        val alarmManager = (getSystemService(ALARM_SERVICE) as? AlarmManager) ?: return
        val baseCode = task.id.hashCode() and 0x7FFFFFFF

        val intent5m = Intent(this, TaskNotificationReceiver::class.java)
        val pendingIntent5m = PendingIntent.getBroadcast(
            this,
            baseCode,
            intent5m,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent5m)

        val intentDue = Intent(this, TaskNotificationReceiver::class.java)
        val pendingIntentDue = PendingIntent.getBroadcast(
            this,
            baseCode + 1,
            intentDue,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntentDue)
    }

    // ---------- Notes ----------

    private fun renderNotes() {
        notesList.removeAllViews()
        if (notes.isEmpty()) {
            tvEmptyNotes.visibility = View.VISIBLE
            return
        }
        tvEmptyNotes.visibility = View.GONE

        val dateFormat = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())

        notes.forEach { note ->
            val noteCard = MaterialCardView(this).apply {
                radius = 32f
                cardElevation = 8f
                setCardBackgroundColor(getColor(R.color.notes_card_bg))
                strokeColor = getColor(R.color.notes_card_stroke)
                strokeWidth = 4
                isClickable = true
                isFocusable = true

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 20
                }

                setOnClickListener { openEditor(note.id) }
            }

            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 28, 32, 28)
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val titleTv = TextView(this).apply {
                text = note.title
                textSize = 17f
                setTextColor(getColor(R.color.text_primary))
                setTypeface(null, android.graphics.Typeface.BOLD)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val deleteBtn = ImageButton(this).apply {
                setImageResource(R.drawable.ic_delete)
                setBackgroundResource(android.R.color.transparent)
                contentDescription = "Delete Note"
                setPadding(8, 8, 8, 8)
                setColorFilter(getColor(R.color.text_secondary))
                setOnClickListener {
                    notes.remove(note)
                    saveNotes()
                    renderNotes()
                }
            }

            header.addView(titleTv)
            header.addView(deleteBtn)

            container.addView(header)

            val snippet = note.snippet
            if (snippet.isNotEmpty()) {
                val snippetTv = TextView(this).apply {
                    text = snippet
                    textSize = 14f
                    setTextColor(getColor(R.color.text_secondary))
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, 8, 0, 12)
                }
                container.addView(snippetTv)
            }

            val dateTv = TextView(this).apply {
                text = dateFormat.format(Date(note.updatedAt))
                textSize = 12f
                setTextColor(getColor(R.color.text_hint))
                setPadding(0, 4, 0, 0)
            }

            container.addView(dateTv)
            noteCard.addView(container)

            notesList.addView(noteCard)
        }
    }

    private fun openEditor(noteId: String?) {
        editingNoteId = noteId
        val note = notes.find { it.id == noteId }

        if (note != null) {
            tvEditorTitle.text = "Edit Note"
            etNote.setText(note.content)
            btnDeleteNote.visibility = View.VISIBLE
        } else {
            tvEditorTitle.text = "New Note"
            etNote.setText("")
            btnDeleteNote.visibility = View.GONE
        }

        show(editorScreen)
        etNote.requestFocus()
        etNote.setSelection(etNote.text.length)
    }

    private fun saveCurrentNote() {
        val content = etNote.text.toString().trim()
        val currentId = editingNoteId

        if (content.isBlank()) {
            if (currentId != null) {
                notes.removeAll { it.id == currentId }
                saveNotes()
            }
        } else {
            val existing = notes.find { it.id == currentId }
            if (existing != null) {
                existing.content = content
                existing.updatedAt = System.currentTimeMillis()
            } else {
                notes.add(0, Note(content = content))
            }
            saveNotes()
        }
        editingNoteId = null
    }

    // ---------- Browser Search ----------

    // Encodes the query and opens Google search in the default web browser
    private fun performSearch() {
        val query = etSearch.text.toString().trim()
        if (query.isEmpty()) {
            Toast.makeText(this, "Type something to search", Toast.LENGTH_SHORT).show()
            return
        }
        hideKeyboard()
        val searchIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)))
        startActivity(searchIntent)
        etSearch.setText("")
    }

    // ---------- Weather ----------

    private fun loadWeather() {
        Thread {
            try {
                val response = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=23.81&longitude=90.41&current=temperature_2m"
                ).readText()

                val json = JSONObject(response)
                val current = json.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").roundToInt()

                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tvWeather.text = "$temp°"
                        tvWeatherCity.text = "Dhaka"
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        tvWeather.text = "--°"
                        tvWeatherCity.text = "Set weather"
                    }
                }
            }
        }.start()
    }

    // ---------- Data Persistence ----------

    private val prefs by lazy { getSharedPreferences("myhome_prefs", MODE_PRIVATE) }

    private fun loadData() {
        tasks.clear()
        notes.clear()

        val tasksJsonStr = prefs.getString("tasks_json", null)
        if (tasksJsonStr != null) {
            try {
                val array = JSONArray(tasksJsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val task = Task(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        text = obj.getString("text"),
                        done = obj.getBoolean("done"),
                        dueTime = if (obj.has("dueTime") && !obj.isNull("dueTime")) obj.getLong("dueTime") else null,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    )
                    tasks.add(task)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            val legacyPrefs = getSharedPreferences("myhome", MODE_PRIVATE)
            val legacyTasks = legacyPrefs.getString("tasks", "") ?: ""
            legacyTasks.split("\n").filter { it.length > 2 }.forEach { line ->
                val done = line[0] == '1'
                val text = line.substring(2)
                tasks.add(Task(text = text, done = done))
            }
            if (tasks.isNotEmpty()) saveTasks()
        }

        val notesJsonStr = prefs.getString("notes_json", null)
        if (notesJsonStr != null) {
            try {
                val array = JSONArray(notesJsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    notes.add(
                        Note(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            content = obj.getString("content"),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            val legacyPrefs = getSharedPreferences("myhome", MODE_PRIVATE)
            val legacyNotes = legacyPrefs.getString("notes", "") ?: ""
            legacyNotes.split("\u0001").filter { it.isNotBlank() }.forEach { content ->
                notes.add(Note(content = content))
            }
            if (notes.isNotEmpty()) saveNotes()
        }
    }

    private fun saveTasks() {
        val array = JSONArray()
        for (task in tasks) {
            val obj = JSONObject().apply {
                put("id", task.id)
                put("text", task.text)
                put("done", task.done)
                if (task.dueTime != null) put("dueTime", task.dueTime) else put("dueTime", JSONObject.NULL)
                put("createdAt", task.createdAt)
            }
            array.put(obj)
        }
        prefs.edit().putString("tasks_json", array.toString()).apply()
    }

    private fun saveNotes() {
        val array = JSONArray()
        for (note in notes) {
            val obj = JSONObject().apply {
                put("id", note.id)
                put("content", note.content)
                put("updatedAt", note.updatedAt)
            }
            array.put(obj)
        }
        prefs.edit().putString("notes_json", array.toString()).apply()
    }
}
