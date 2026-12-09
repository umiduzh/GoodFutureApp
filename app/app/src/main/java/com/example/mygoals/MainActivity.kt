package com.example.mygoals

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class TaskItem(
    val id: Long,
    val title: String,
    val isDone: Boolean,
    val isWeekly: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF4F6F9)) {
                    MyGoalsApp()
                }
            }
        }
    }
}

@Composable
fun MyGoalsApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("my_goals_prefs", Context.MODE_PRIVATE) }

    var tasks by remember { mutableStateOf(loadTasks(prefs)) }
    var yesterdayPct by remember { mutableIntStateOf(prefs.getInt("yesterday_pct", 65)) }
    var lastWeekPct by remember { mutableIntStateOf(prefs.getInt("last_week_pct", 70)) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var newTaskText by remember { mutableStateOf("") }

    val dailyTasks = tasks.filter { !it.isWeekly }
    val weeklyTasks = tasks.filter { it.isWeekly }

    val dailyPct = if (dailyTasks.isEmpty()) 0 else (dailyTasks.count { it.isDone } * 100) / dailyTasks.size
    val weeklyPct = if (weeklyTasks.isEmpty()) 0 else (weeklyTasks.count { it.isDone } * 100) / weeklyTasks.size

    val dailyDiff = dailyPct - yesterdayPct
    val weeklyDiff = weeklyPct - lastWeekPct

    fun updateTasks(newList: List<TaskItem>) {
        tasks = newList
        saveTasks(prefs, newList)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("My Goals", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            OutlinedButton(onClick = {
                yesterdayPct = dailyPct
                prefs.edit().putInt("yesterday_pct", yesterdayPct).apply()
                updateTasks(tasks.map { if (!it.isWeekly) it.copy(isDone = false) else it })
            }) {
                Text("End Day", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                title = "Today's Progress",
                percentage = dailyPct,
                diff = dailyDiff,
                compareLabel = "vs yesterday",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Weekly Progress",
                percentage = weeklyPct,
                diff = weeklyDiff,
                compareLabel = "vs last week",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                Text("Daily Tasks", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
            }
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                Text("Weekly Goals", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTaskText,
                onValueChange = { newTaskText = it },
                placeholder = { Text(if (selectedTab == 0) "Add a daily task..." else "Add a weekly goal...") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (newTaskText.isNotBlank()) {
                        val item = TaskItem(
                            id = System.currentTimeMillis(),
                            title = newTaskText.trim(),
                            isDone = false,
                            isWeekly = selectedTab == 1
                        )
                        updateTasks(tasks + item)
                        newTaskText = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add task")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val currentList = if (selectedTab == 0) dailyTasks else weeklyTasks
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(currentList, key = { it.id }) { task ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                updateTasks(tasks.map {
                                    if (it.id == task.id) it.copy(isDone = !it.isDone) else it
                                })
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isDone,
                            onCheckedChange = { checked ->
                                updateTasks(tasks.map {
                                    if (it.id == task.id) it.copy(isDone = checked) else it
                                })
                            }
                        )
                        Text(
                            text = task.title,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                            textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (task.isDone) Color.Gray else Color.Black
                        )
                        IconButton(onClick = {
                            updateTasks(tasks.filter { it.id != task.id })
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    percentage: Int,
    diff: Int,
    compareLabel: String,
    modifier: Modifier = Modifier
) {
    val isUp = diff >= 0
    val badgeBg = if (isUp) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
    val badgeText = if (isUp) Color(0xFF15803D) else Color(0xFFB91C1C)
    val sign = if (diff > 0) "+$diff%" else "$diff%"
    val trendText = if (isUp) "↑ Up" else "↓ Down"

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 13.sp, color = Color.Gray)
            Spacer(modifier = Modifier.height(4.dp))
            Text("$percentage%", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .background(badgeBg, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("$trendText: $sign", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = badgeText)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(compareLabel, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

fun saveTasks(prefs: android.content.SharedPreferences, tasks: List<TaskItem>) {
    val array = JSONArray()
    tasks.forEach {
        val obj = JSONObject()
        obj.put("id", it.id)
        obj.put("title", it.title)
        obj.put("isDone", it.isDone)
        obj.put("isWeekly", it.isWeekly)
        array.put(obj)
    }
    prefs.edit().putString("tasks_json", array.toString()).apply()
}

fun loadTasks(prefs: android.content.SharedPreferences): List<TaskItem> {
    val json = prefs.getString("tasks_json", null) ?: return listOf(
        TaskItem(1, "Morning workout", true, false),
        TaskItem(2, "Learn 20 new English words", false, false),
        TaskItem(3, "Read one book chapter this week", false, true)
    )
    val array = JSONArray(json)
    val list = mutableListOf<TaskItem>()
    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(
            TaskItem(
                id = obj.getLong("id"),
                title = obj.getString("title"),
                isDone = obj.getBoolean("isDone"),
                isWeekly = obj.getBoolean("isWeekly")
            )
        )
    }
    return list
}
