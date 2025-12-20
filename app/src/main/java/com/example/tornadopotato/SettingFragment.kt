package com.example.tornadopotato

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.tornadopotato.db.CurrentUser
import com.example.tornadopotato.models.UserInfo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.auth.ktx.userProfileChangeRequest
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class SettingFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var usersRef: DatabaseReference
    private lateinit var loginLayout: LinearLayout
    private lateinit var logoutLayout: LinearLayout
    private lateinit var nicknameTextView: TextView

    private val TAG = "SettingFragment"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        auth = Firebase.auth
        usersRef = Firebase.database.reference.child("users")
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
            val email = idInput.text.toString()
            val password = passwordInput.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter email and password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity()) { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(requireContext(), "Login successful", Toast.LENGTH_SHORT).show()
                    } else {
                        Log.e(TAG, "signInWithEmail:failure", task.exception)
                        Toast.makeText(requireContext(), "Authentication failed.", Toast.LENGTH_SHORT).show()
                    }
                }
        }

        registerButton.setOnClickListener {
            showRegisterPopup()
        }

        logoutButton.setOnClickListener {
            auth.signOut()
        }

        CurrentUser.user.observe(viewLifecycleOwner) {
            updateUi(it)
        }
    }

    private fun updateUi(user: FirebaseUser?) {
        if (user != null) {
            loginLayout.visibility = View.GONE
            logoutLayout.visibility = View.VISIBLE
            nicknameTextView.text = "Welcome, ${user.displayName ?: user.email}"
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
            val email = idInput.text.toString()
            val password = passwordInput.text.toString()
            val passwordConfirm = passwordConfirmInput.text.toString()
            val nickname = nicknameInput.text.toString()

            if (email.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty() || nickname.isEmpty()) {
                Toast.makeText(requireContext(), "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != passwordConfirm) {
                Toast.makeText(requireContext(), "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(requireActivity()) { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser!!
                        val profileUpdates = userProfileChangeRequest {
                            displayName = nickname
                        }
                        user.updateProfile(profileUpdates).addOnCompleteListener { 
                            val userInfo = UserInfo(email, nickname)
                            usersRef.child(user.uid).setValue(userInfo).addOnCompleteListener {
                                Toast.makeText(requireContext(), "Registration successful", Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            }
                        }
                    } else {
                        Log.e(TAG, "createUserWithEmail:failure", task.exception)
                        Toast.makeText(requireContext(), "Registration failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        dialog.show()
    }
}