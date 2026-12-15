package com.example.employeedetails.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.TextView

/**
 * Shared avatar palette and safe tinting helper for employee initials badges.
 */
object AvatarUtils {

    private val avatarColorPalette = intArrayOf(
        Color.parseColor("#3B82F6"), // Blue
        Color.parseColor("#8B5CF6"), // Purple
        Color.parseColor("#EC4899"), // Pink
        Color.parseColor("#10B981"), // Emerald
        Color.parseColor("#F59E0B"), // Amber
        Color.parseColor("#06B6D4"), // Cyan
        Color.parseColor("#6366F1")  // Indigo
    )

    /**
     * Deterministically maps an employee name to an avatar background color.
     * Masks the sign bit to prevent negative indices on [Int.MIN_VALUE] hash codes.
     */
    fun colorForName(name: String): Int {
        val index = (name.hashCode() and 0x7fffffff) % avatarColorPalette.size
        return avatarColorPalette[index]
    }

    /**
     * Applies the deterministic avatar background tint safely without mutating
     * shared drawable [android.graphics.drawable.Drawable.ConstantState].
     */
    fun bindAvatar(avatarView: TextView, name: String, initial: String) {
        avatarView.text = initial
        avatarView.backgroundTintList = ColorStateList.valueOf(colorForName(name))
    }
}
