package com.example.tornadopotato

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.tornadopotato.db.AppDatabase
import com.example.tornadopotato.db.CurrentUser
import com.example.tornadopotato.db.User
import kotlinx.coroutines.launch

class SettingFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var loginLayout: LinearLayout
    private lateinit var logoutLayout: LinearLayout
    private lateinit var nicknameTextView: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        db = AppDatabase.getDatabase(requireContext())
        return inflater.inflate(R.layout.fragment_setting, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loginLayout = view.findViewById(R.id.login_layout)
        logoutLayout = view.findViewById(R.id.logout_layout)
        nicknameTextView = view.findViewById(R.id.nickname_textview)

        val idInput: EditText = view.findViewById(R.id.id_input)
        val passwordInput: EditText = view.findViewById(R.id.password_input)
        val loginButton: Button = view.findViewById(R.id.login_button)
        val registerButton: Button = view.findViewById(R.id.register_button)
        val logoutButton: Button = view.findViewById(R.id.logout_button)

        loginButton.setOnClickListener {
            val id = idInput.text.toString()
            val password = passwordInput.text.toString()

            if (id.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter ID and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val user = db.userDao().getUserById(id)
                if (user != null && user.pass == password) {
                    CurrentUser.login(user)
                    Toast.makeText(requireContext(), "Login successful", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Invalid ID or password", Toast.LENGTH_SHORT).show()
                }
            }
        }

        registerButton.setOnClickListener {
            showRegisterPopup()
        }

        logoutButton.setOnClickListener {
            CurrentUser.logout()
        }

        CurrentUser.user.observe(viewLifecycleOwner) {
            updateUi(it)
        }
    }

    private fun updateUi(user: User?) {
        if (user != null) {
            loginLayout.visibility = View.GONE
            logoutLayout.visibility = View.VISIBLE
            nicknameTextView.text = "Welcome, ${user.name}"
        } else {
            loginLayout.visibility = View.VISIBLE
            logoutLayout.visibility = View.GONE
        }
    }

    private fun showRegisterPopup() {
        val builder = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val dialogView = inflater.inflate(R.layout.register_popup, null)
        builder.setView(dialogView)

        val dialog = builder.create()

        val idInput: EditText = dialogView.findViewById(R.id.register_id_input)
        val passwordInput: EditText = dialogView.findViewById(R.id.register_password_input)
        val passwordConfirmInput: EditText = dialogView.findViewById(R.id.register_password_confirm_input)
        val nicknameInput: EditText = dialogView.findViewById(R.id.register_nickname_input)
        val cancelButton: Button = dialogView.findViewById(R.id.cancel_button)
        val confirmButton: Button = dialogView.findViewById(R.id.confirm_button)

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        confirmButton.setOnClickListener {
            val id = idInput.text.toString()
            val password = passwordInput.text.toString()
            val passwordConfirm = passwordConfirmInput.text.toString()
            val nickname = nicknameInput.text.toString()

            if (id.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty() || nickname.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != passwordConfirm) {
                Toast.makeText(requireContext(), "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val existingUser = db.userDao().getUserById(id)
                if (existingUser != null) {
                    Toast.makeText(requireContext(), "User with this ID already exists", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val user = User(id = id, pass = password, name = nickname)
                db.userDao().insertUser(user)
                Toast.makeText(requireContext(), "Registration successful", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }
}