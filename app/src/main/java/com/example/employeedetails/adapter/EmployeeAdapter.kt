package com.example.employeedetails.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.employeedetails.R
import com.example.employeedetails.databinding.ItemEmployeeBinding
import com.example.employeedetails.model.Employee
import com.example.employeedetails.ui.AvatarUtils

/**
 * RecyclerView Adapter utilizing [ListAdapter] and [DiffUtil] for smooth animations,
 * zero flickering, and optimal UI performance.
 */
class EmployeeAdapter(
    private val onItemClick: (Employee) -> Unit
) : ListAdapter<Employee, EmployeeAdapter.EmployeeViewHolder>(EmployeeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EmployeeViewHolder {
        val binding = ItemEmployeeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return EmployeeViewHolder(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: EmployeeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class EmployeeViewHolder(
        private val binding: ItemEmployeeBinding,
        private val onItemClick: (Employee) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(employee: Employee) {
            val context = binding.root.context
            with(binding) {
                AvatarUtils.bindAvatar(tvAvatar, employee.name, employee.initial)

                tvEmployeeName.text = employee.displayName(context.getString(R.string.unknown_employee))
                tvEmployeeAge.text = context.getString(R.string.employee_age_short, employee.age)
                tvEmployeeSalary.text = context.getString(R.string.employee_salary_short, employee.formattedSalary)

                root.setOnClickListener {
                    onItemClick(employee)
                }
            }
        }
    }

    private class EmployeeDiffCallback : DiffUtil.ItemCallback<Employee>() {
        override fun areItemsTheSame(oldItem: Employee, newItem: Employee): Boolean {
            return oldItem.name == newItem.name &&
                oldItem.age == newItem.age &&
                oldItem.salary == newItem.salary
        }

        override fun areContentsTheSame(oldItem: Employee, newItem: Employee): Boolean {
            return oldItem == newItem
        }
    }
}
