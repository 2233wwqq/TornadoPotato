package com.example.tornadopotato

import android.app.Dialog
import android.graphics.Point
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.CheckBox
import android.widget.RadioButton
import androidx.fragment.app.Fragment
import androidx.transition.TransitionManager
import com.example.tornadopotato.databinding.DialogAddDayTimesetBinding
import com.example.tornadopotato.databinding.DialogAddRepeatBinding
import com.example.tornadopotato.databinding.DialogAddTimesetBinding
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
//            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.periodSectionContent.visibility == View.VISIBLE
            dialogBinding.periodSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.periodSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        dialogBinding.detailsSectionTitle.setOnClickListener {
//            TransitionManager.beginDelayedTransition(dialogBinding.dialogContentLayout)
            val isVisible = dialogBinding.detailsSectionContent.visibility == View.VISIBLE
            dialogBinding.detailsSectionContent.visibility = if (isVisible) View.GONE else View.VISIBLE
            dialogBinding.detailsSectionTitle.setCompoundDrawablesWithIntrinsicBounds(0, 0,
                if (isVisible) android.R.drawable.arrow_down_float else android.R.drawable.arrow_up_float, 0)
        }

        val radioButtons = listOf<RadioButton>(dialogBinding.noDeadlineRadio, dialogBinding.hoursRadio, dialogBinding.daysRadio, dialogBinding.directChoiceRadio)

        fun updateRadioButtons(selected: RadioButton) {
            radioButtons.forEach { it.isChecked = it.id == selected.id }
            dialogBinding.deadlineOptionsLayout.visibility = if (selected.id == R.id.direct_choice_radio) View.VISIBLE else View.GONE
            dialogBinding.hoursInput.isEnabled = selected.id == R.id.hours_radio
            dialogBinding.daysInput.isEnabled = selected.id == R.id.days_radio
            dialogBinding.daysTimePickerButton.visibility = if (selected.id == R.id.days_radio) View.VISIBLE else View.GONE

            // 반복 기능 활성화/비활성화
            dialogBinding.repeatSwitch.isEnabled = selected.id != R.id.direct_choice_radio
            if (selected.id == R.id.direct_choice_radio) {
                dialogBinding.repeatSwitch.isChecked = false
            }
        }

        radioButtons.forEach { button ->
            button.setOnClickListener {
                updateRadioButtons(button)
            }
        }

        dialogBinding.hoursInput.setOnClickListener {
            updateRadioButtons(dialogBinding.hoursRadio)
        }

        dialogBinding.daysInput.setOnClickListener {
            updateRadioButtons(dialogBinding.daysRadio)
        }

        dialogBinding.daysTimePickerButton.setOnClickListener {
            showDayTimeSetDialog(dialogBinding)
        }

        dialogBinding.repeatSwitch.setOnCheckedChangeListener { _, isChecked ->
            dialogBinding.repeatSummaryText.visibility = if (isChecked) View.VISIBLE else View.GONE
            if(isChecked) {
                showRepeatDialog(dialogBinding)
            }
        }

        dialogBinding.directChoiceDatetimeButton.setOnClickListener {
            showTimeSetDialog(dialogBinding)
        }

        // Set initial state
        dialogBinding.noDeadlineRadio.isChecked = true
        updateRadioButtons(dialogBinding.noDeadlineRadio)
        dialogBinding.daysTimePickerButton.text = "23:59"


        dialogBinding.closeButton.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.doneButton.setOnClickListener {
            // TODO: 입력된 정보로 할 일 추가하는 로직 구현
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDayTimeSetDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddDayTimesetBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        val timePicker = dialogBinding.dayTimePicker
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        dialogBinding.cancelButtonDayTimeset.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.okButtonDayTimeset.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            addTodoBinding.daysTimePickerButton.text = String.format("%02d:%02d", hour, minute)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showTimeSetDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddTimesetBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 1)

        var selectedYear = calendar.get(Calendar.YEAR)
        var selectedMonth = calendar.get(Calendar.MONTH)
        var selectedDay = calendar.get(Calendar.DAY_OF_MONTH)

        dialogBinding.datePickerTimeset.date = calendar.timeInMillis

        dialogBinding.datePickerTimeset.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedYear = year
            selectedMonth = month
            selectedDay = dayOfMonth
        }

        val timePicker = dialogBinding.timePickerTimeset
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 23
            timePicker.minute = 59
        } else {
            timePicker.currentHour = 23
            timePicker.currentMinute = 59
        }

        dialogBinding.cancelButtonTimeset.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.okButtonTimeset.setOnClickListener {
            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            addTodoBinding.directChoiceDatetimeButton.text = "$selectedYear-${selectedMonth + 1}-$selectedDay ${String.format("%02d:%02d", hour, minute)}"

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showRepeatDialog(addTodoBinding: DialogAddTodoBinding) {
        val dialogBinding = DialogAddRepeatBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)

        val windowManager = requireActivity().windowManager
        val width: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowMetrics = windowManager.currentWindowMetrics
            width = (windowMetrics.bounds.width() * 0.9).toInt()
        } else {
            val display = windowManager.defaultDisplay
            val size = Point()
            display.getSize(size)
            width = (size.x * 0.9).toInt()
        }
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)


        val timePicker = dialogBinding.timePickerRepeat
        if (Build.VERSION.SDK_INT >= 23) {
            timePicker.hour = 0
            timePicker.minute = 0
        } else {
            timePicker.currentHour = 0
            timePicker.currentMinute = 0
        }

        dialog.setOnCancelListener {
            addTodoBinding.repeatSwitch.isChecked = false
        }

        dialogBinding.cancelButtonRepeat.setOnClickListener {
            addTodoBinding.repeatSwitch.isChecked = false
            dialog.dismiss()
        }

        dialogBinding.okButtonRepeat.setOnClickListener {
            val days = mutableListOf<String>()
            if (dialogBinding.checkMon.isChecked) days.add("월")
            if (dialogBinding.checkTue.isChecked) days.add("화")
            if (dialogBinding.checkWed.isChecked) days.add("수")
            if (dialogBinding.checkThu.isChecked) days.add("목")
            if (dialogBinding.checkFri.isChecked) days.add("금")
            if (dialogBinding.checkSat.isChecked) days.add("토")
            if (dialogBinding.checkSun.isChecked) days.add("일")

            val hour = if (Build.VERSION.SDK_INT >= 23) timePicker.hour else timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= 23) timePicker.minute else timePicker.currentMinute

            val dayString = if (days.size == 7) "매일" else if(days.isEmpty()) "반복 없음" else days.joinToString(", ")
            val summary = "$dayString\n${String.format("%02d:%02d", hour, minute)}마다"
            addTodoBinding.repeatSummaryText.text = summary

            if(days.isEmpty()){
                addTodoBinding.repeatSwitch.isChecked = false
            }

            dialog.dismiss()
        }

        dialog.show()
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
