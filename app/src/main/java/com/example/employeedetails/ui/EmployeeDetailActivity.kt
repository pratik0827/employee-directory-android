package com.example.employeedetails.ui

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.employeedetails.R
import com.example.employeedetails.databinding.ActivityEmployeeDetailBinding
import com.example.employeedetails.model.Employee

/**
 * Detail Activity displaying comprehensive information for the selected employee.
 * Safely deserializes the [Employee] parcelable with backward compatibility across Android API versions.
 */
class EmployeeDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmployeeDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmployeeDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        populateEmployeeDetails()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            // Respects Android back navigation stack
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun populateEmployeeDetails() {
        val employee: Employee? = extractEmployeeFromIntent()

        if (employee == null) {
            Toast.makeText(this, R.string.error_no_employee_data, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val displayName = employee.displayName(getString(R.string.unknown_employee))

        with(binding) {
            AvatarUtils.bindAvatar(tvDetailAvatar, employee.name, employee.initial)

            // Header summary
            tvDetailNameHeader.text = displayName

            // Detailed structured attributes
            tvDetailFullName.text = displayName
            tvDetailAge.text = getString(R.string.label_years, employee.age)
            tvDetailSalary.text = getString(R.string.label_salary_formatted, employee.salary)
            tvDetailAnnualSalary.text = getString(
                R.string.label_annual_salary_formatted,
                employee.salary.toLong() * 12L
            )
        }
    }

    /**
     * Backward-compatible Parcelable retrieval supporting Android 13+ (API 33, Tiramisu)
     * type-safe API as well as legacy Android API versions.
     */
    private fun extractEmployeeFromIntent(): Employee? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_EMPLOYEE, Employee::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_EMPLOYEE)
        }
    }

    companion object {
        const val EXTRA_EMPLOYEE = "com.example.employeedetails.EXTRA_EMPLOYEE"
    }
}
