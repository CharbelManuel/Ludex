package com.example.ludex

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.ludex.data.local.LudexDatabase
import com.example.ludex.data.local.dao.UserDao
import com.example.ludex.data.local.entity.UserEntity
import com.example.ludex.databinding.ActivityMainBinding
import com.example.ludex.ui.UserAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var userDao: UserDao
    private val userAdapter = UserAdapter()

    private var usersJob: Job? = null
    private var allUsers: List<UserEntity> = emptyList()

    private val prefs by lazy {
        getSharedPreferences("ludex_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val db = LudexDatabase.getInstance(applicationContext)
        userDao = db.userDao()

        setupRecycler()
        setupAuthButtons()
        setupSearchButtons()

        val loggedInUserId = getLoggedInUserId()
        if (loggedInUserId != null) {
            showUserList()
            observeAllUsers()
        } else {
            showAuth()
        }
    }

    private fun setupRecycler() {
        binding.recyclerUsers.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = userAdapter
        }
    }

    private fun setupAuthButtons() {
        binding.buttonSignUp.setOnClickListener { handleSignUp() }
        binding.buttonSignIn.setOnClickListener { handleSignIn() }
        binding.buttonSignOut.setOnClickListener { handleSignOut() }
    }

    private fun setupSearchButtons() {
        binding.buttonSearch.setOnClickListener {
            val query = binding.editSearch.text.toString().trim()
            updateDisplayedUsers(query.ifBlank { null })
        }

        binding.buttonShowAll.setOnClickListener {
            binding.editSearch.setText("")
            updateDisplayedUsers(null)
        }
    }

    private fun handleSignUp() {
        val username = binding.editUsername.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val password = binding.editPassword.text.toString().trim()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val userId = withContext(Dispatchers.IO) {
                val existing = userDao.getUserByEmail(email)
                if (existing != null) {
                    -1L
                } else {
                    val user = UserEntity(
                        username = username,
                        email = email,
                        // For now, we store the raw password in passwordHash.
                        // In a real app, hash it before saving.
                        password= password,
                    )
                    userDao.insertUser(user)
                }
            }

            if (userId == -1L) {
                Toast.makeText(this@MainActivity, "Email already in use", Toast.LENGTH_SHORT)
                    .show()
            } else {
                saveLoggedInUserId(userId)
                clearAuthFields()
                showUserList()
                observeAllUsers()
            }
        }
    }

    private fun handleSignIn() {
        val email = binding.editEmail.text.toString().trim()
        val password = binding.editPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val user = withContext(Dispatchers.IO) {
                userDao.getUserByEmail(email)
            }

            if (user == null || user.password != password) {
                Toast.makeText(
                    this@MainActivity,
                    "Invalid email or password",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                saveLoggedInUserId(user.id)
                clearAuthFields()
                showUserList()
                observeAllUsers()
            }
        }
    }

    private fun handleSignOut() {
        clearLoggedInUserId()
        usersJob?.cancel()
        userAdapter.submitList(emptyList())
        showAuth()
    }

    private fun observeAllUsers() {
        usersJob?.cancel()
        usersJob = lifecycleScope.launch {
            userDao.getAllUsers().collectLatest { users ->
                allUsers = users
                val currentQuery = binding.editSearch.text.toString().trim()
                updateDisplayedUsers(currentQuery.ifBlank { null })
            }
        }
    }

    private fun updateDisplayedUsers(query: String?) {
        val filtered = if (query.isNullOrBlank()) {
            allUsers
        } else {
            val q = query.lowercase()
            allUsers.filter { user ->
                user.username.lowercase().contains(q) ||
                        user.email.lowercase().contains(q)
            }
        }
        userAdapter.submitList(filtered)
    }

    private fun showAuth() {
        binding.authGroup.isVisible = true
        binding.userListGroup.isVisible = false
    }

    private fun showUserList() {
        binding.authGroup.isVisible = false
        binding.userListGroup.isVisible = true
    }

    private fun saveLoggedInUserId(id: Long) {
        prefs.edit().putLong("logged_in_user_id", id).apply()
    }

    private fun getLoggedInUserId(): Long? {
        val id = prefs.getLong("logged_in_user_id", -1L)
        return if (id == -1L) null else id
    }

    private fun clearLoggedInUserId() {
        prefs.edit().remove("logged_in_user_id").apply()
    }

    private fun clearAuthFields() {
        binding.editUsername.text?.clear()
        binding.editEmail.text?.clear()
        binding.editPassword.text?.clear()
    }
}