package com.example.tornadopotato

import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.Fragment
import androidx.transition.TransitionManager
import com.example.tornadopotato.databinding.FragmentTodoBinding
import com.example.tornadopotato.databinding.DialogAddTodoBinding
import java.util.Calendar

class TodoFragment : Fragment() {

    private var _binding: FragmentTodoBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.calendarViewButton.setOnClickListener {
            TransitionManager.beginDelayedTransition(binding.constraintLayout)
            binding.calendarView.visibility = if (binding.calendarView.visibility == View.VISIBLE) {
                View.GONE
            } else {
                View.VISIBLE
            }
        }

        binding.noDeadlineButton.setOnClickListener {
            // TODO: 마감 기한 없는 과제 화면으로 전환하는 로직 구현
        }

        binding.fabAddTodo.setOnClickListener {
            showAddTodoDialog()
        }
    }

    private fun showAddTodoDialog() {
        val dialogBinding = DialogAddTodoBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        // Set dialog width and height
        val windowManager = requireActivity().windowManager
        val width: Int
        val height: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            width = (windowMetrics.bounds.width() * 0.9).toInt()
            height = (windowMetrics.bounds.height() * 0.8).toInt()
        } else {
            val display = windowManager.defaultDisplay
            val size = Point()
            display.getSize(size)
            width = (size.x * 0.9).toInt()
            height = (size.y * 0.8).toInt()
        }
        dialog.window?.setLayout(width, height)

        // Section visibility toggle with arrow rotation
        dialogBinding.periodSectionTitle.setOnClickListener {
            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.periodSectionContent.visibility == View.VISIBLE
            dialogBinding.periodSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.periodSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        dialogBinding.detailsSectionTitle.setOnClickListener {
            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.detailsSectionContent.visibility == View.VISIBLE
            dialogBinding.detailsSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.detailsSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        // Handle "no deadline" checkbox
        dialogBinding.noDeadlineCheckbox.setOnCheckedChangeListener { _, isChecked ->
            dialogBinding.deadlineOptionsLayout.visibility = if (isChecked) View.GONE else View.VISIBLE
        }

        val calendar = Calendar.getInstance()

        dialogBinding.datePickerButton.setOnClickListener {
            val datePickerDialog = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    dialogBinding.datePickerButton.text = "$year-${month + 1}-$dayOfMonth"
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.show()
        }

        dialogBinding.timePickerButton.setOnClickListener {
            val timePickerDialog = TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    dialogBinding.timePickerButton.text = String.format("%02d:%02d", hourOfDay, minute)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            )
            timePickerDialog.show()
        }

        dialogBinding.closeButton.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.doneButton.setOnClickListener {
            // TODO: 입력된 정보로 할 일 추가하는 로직 구현
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
