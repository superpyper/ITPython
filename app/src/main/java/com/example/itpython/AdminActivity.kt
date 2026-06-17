package com.example.itpython

import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.itpython.database.SimpleDBManager
import com.example.itpython.database.SQLiteHelper
import com.example.itpython.database.AdminUser
import kotlinx.coroutines.*

class AdminActivity : AppCompatActivity() {

    private lateinit var dbManager: SimpleDBManager
    private lateinit var sqliteHelper: SQLiteHelper
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AdminUserAdapter
    private val usersList = mutableListOf<AdminUser>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        dbManager = SimpleDBManager(this)
        sqliteHelper = SQLiteHelper(this)
        recyclerView = findViewById(R.id.recyclerViewUsers)
        recyclerView.layoutManager = LinearLayoutManager(this)

        loadUsers()
    }

    private fun loadUsers() {
        CoroutineScope(Dispatchers.Main).launch {
            val users = withContext(Dispatchers.IO) {
                dbManager.getAllUsers()
            }
            usersList.clear()
            usersList.addAll(users)
            adapter = AdminUserAdapter(
                usersList,
                { user: AdminUser -> showUserProgressDialog(user) },
                { user: AdminUser -> showDeleteUserDialog(user) }
            )
            recyclerView.adapter = adapter
        }
    }

    private fun showUserProgressDialog(user: AdminUser) {
        val message = """
            СТАТИСТИКА ПОЛЬЗОВАТЕЛЯ
            
            👤 Имя: ${user.username}
            📧 Email: ${user.email}
            ⭐ Очки: ${user.totalScore}
            ✅ Правильно: ${user.totalCorrect}
            📊 Всего вопросов: ${user.totalQuestions}
            📚 Пройдено уроков: ${user.completedLessonsCount}
            📖 Номера уроков: ${if (user.completedLessons.isEmpty()) "нет" else user.completedLessons}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("📊 Прогресс пользователя")
            .setMessage(message)
            .setPositiveButton("OK") { _, _ -> }
            .setNeutralButton("🔄 Сбросить прогресс") { _, _ ->
                resetUserProgress(user.userId, user.username)
            }
            .show()
    }

    private fun resetUserProgress(userId: String, username: String) {
        AlertDialog.Builder(this)
            .setTitle("Сброс прогресса")
            .setMessage("Вы уверены, что хотите сбросить прогресс пользователя $username?")
            .setPositiveButton("Да") { _, _ ->
                CoroutineScope(Dispatchers.Main).launch {
                    withContext(Dispatchers.IO) {
                        dbManager.resetProgress(userId)
                    }
                    Toast.makeText(
                        this@AdminActivity,
                        "✅ Прогресс пользователя $username сброшен",
                        Toast.LENGTH_LONG
                    ).show()
                    loadUsers()
                }
            }
            .setNegativeButton("Нет") { _, _ -> }
            .show()
    }

    private fun showDeleteUserDialog(user: AdminUser) {
        AlertDialog.Builder(this)
            .setTitle("⚠️ Удаление пользователя")
            .setMessage("""
                ВНИМАНИЕ! Вы собираетесь удалить пользователя:
                
                👤 Имя: ${user.username}
                📧 Email: ${user.email}
                ⭐ Очки: ${user.totalScore}
                📚 Пройдено уроков: ${user.completedLessonsCount}
                
                Пользователь будет удален из базы данных.
                Весь прогресс будет потерян.
                
                Это действие НЕОБРАТИМО!
                
                Удалить пользователя?
            """.trimIndent())
            .setPositiveButton("🗑️ Удалить") { _, _ ->
                deleteUser(user)
            }
            .setNegativeButton("Отмена") { _, _ -> }
            .setNeutralButton("⚠️ Удалить ВСЕХ") { _, _ ->
                showDeleteAllUsersDialog()
            }
            .show()
    }

    // ИСПРАВЛЕНО: используем sqliteHelper вместо dbManager
    private fun deleteUser(user: AdminUser) {
        CoroutineScope(Dispatchers.Main).launch {
            val progressDialog = AlertDialog.Builder(this@AdminActivity)
                .setTitle("Удаление...")
                .setMessage("Удаление пользователя ${user.username} из базы данных...")
                .setCancelable(false)
                .create()
            progressDialog.show()

            try {
                val deleted = withContext(Dispatchers.IO) {
                    sqliteHelper.deleteUserFromSQL(user.userId)
                }

                progressDialog.dismiss()

                if (deleted) {
                    Toast.makeText(
                        this@AdminActivity,
                        "✅ Пользователь ${user.username} удален из базы данных",
                        Toast.LENGTH_LONG
                    ).show()
                    loadUsers()
                } else {
                    Toast.makeText(
                        this@AdminActivity,
                        "❌ Ошибка при удалении пользователя",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(
                    this@AdminActivity,
                    "❌ Ошибка: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showDeleteAllUsersDialog() {
        val input = EditText(this)
        input.hint = "Введите 'УДАЛИТЬ ВСЕХ'"

        AlertDialog.Builder(this)
            .setTitle("⚠️ УДАЛЕНИЕ ВСЕХ ПОЛЬЗОВАТЕЛЕЙ")
            .setMessage("""
                ВНИМАНИЕ! Это действие удалит ВСЕХ пользователей из базы данных!
                
                Будут удалены:
                - Все пользователи
                - Весь прогресс
                
                Это действие НЕОБРАТИМО!
                
                Введите "УДАЛИТЬ ВСЕХ" для подтверждения:
            """.trimIndent())
            .setView(input)
            .setPositiveButton("Удалить всех") { _, _ ->
                if (input.text.toString() == "УДАЛИТЬ ВСЕХ") {
                    deleteAllUsers()
                } else {
                    Toast.makeText(this, "Неверное подтверждение", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена") { _, _ -> }
            .show()
    }

    // ИСПРАВЛЕНО: используем sqliteHelper вместо dbManager
    private fun deleteAllUsers() {
        CoroutineScope(Dispatchers.Main).launch {
            val progressDialog = AlertDialog.Builder(this@AdminActivity)
                .setTitle("Удаление...")
                .setMessage("Удаление всех пользователей из базы данных...")
                .setCancelable(false)
                .create()
            progressDialog.show()

            try {
                val deleted = withContext(Dispatchers.IO) {
                    sqliteHelper.deleteAllUsers()
                }

                progressDialog.dismiss()

                if (deleted) {
                    Toast.makeText(
                        this@AdminActivity,
                        "✅ Все пользователи удалены из базы данных",
                        Toast.LENGTH_LONG
                    ).show()
                    loadUsers()
                } else {
                    Toast.makeText(
                        this@AdminActivity,
                        "❌ Ошибка при удалении пользователей",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(
                    this@AdminActivity,
                    "❌ Ошибка: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    inner class AdminUserAdapter(
        private val users: List<AdminUser>,
        private val onItemClick: (AdminUser) -> Unit,
        private val onDeleteClick: (AdminUser) -> Unit
    ) : RecyclerView.Adapter<AdminUserAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
            val view = layoutInflater.inflate(R.layout.item_user, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val user = users[position]
            holder.tvUsername.text = user.username
            holder.tvEmail.text = user.email
            holder.tvStats.text = "⭐ ${user.totalScore} очков | 📚 ${user.completedLessonsCount} уроков"

            holder.itemView.setOnClickListener { onItemClick(user) }
            holder.btnDelete.setOnClickListener { onDeleteClick(user) }
        }

        override fun getItemCount() = users.size

        inner class ViewHolder(view: android.view.View) : RecyclerView.ViewHolder(view) {
            val tvUsername: TextView = view.findViewById(R.id.tvUsername)
            val tvEmail: TextView = view.findViewById(R.id.tvEmail)
            val tvStats: TextView = view.findViewById(R.id.tvStats)
            val btnDelete: TextView = view.findViewById(R.id.btnDelete)
        }
    }
}