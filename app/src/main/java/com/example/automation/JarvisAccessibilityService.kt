package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.model.ScreenSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class JarvisAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        captureCurrentScreen()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        if (
            type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            captureCurrentScreen(event.packageName?.toString())
        }
    }

    override fun onInterrupt() {
        // Required override; nothing to interrupt.
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun captureCurrentScreen(fallbackPackage: String? = null): ScreenSnapshot {
        val root = rootInActiveWindow
        if (root == null) {
            val current = _latestSnapshot.value
            return if (fallbackPackage != null && current.packageName.isBlank()) {
                current.copy(packageName = fallbackPackage, capturedAt = System.currentTimeMillis())
                    .also { _latestSnapshot.value = it }
            } else {
                current
            }
        }

        val visibleTexts = LinkedHashSet<String>()
        val clickableLabels = LinkedHashSet<String>()
        val editableFields = LinkedHashSet<String>()
        val pkg = root.packageName?.toString() ?: fallbackPackage.orEmpty()

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 14 || visibleTexts.size > 45) return
            val label = node.text?.toString()?.trim()?.takeIf { it.isNotBlank() }
                ?: node.contentDescription?.toString()?.trim()?.takeIf { it.isNotBlank() }

            if (label != null && label.length <= 140) {
                visibleTexts.add(label)
                if (node.isClickable) {
                    clickableLabels.add(label)
                }
            }
            if (node.isEditable) {
                val hint = label ?: node.hintText?.toString()?.trim() ?: "Text Input"
                editableFields.add(hint)
            }
            for (i in 0 until node.childCount) {
                traverse(node.getChild(i), depth + 1)
            }
        }

        traverse(root, 0)

        val snapshot = ScreenSnapshot(
            packageName = pkg,
            capturedAt = System.currentTimeMillis(),
            visibleTexts = visibleTexts.toList(),
            clickableLabels = clickableLabels.toList(),
            editableFields = editableFields.toList()
        )
        _latestSnapshot.value = snapshot
        return snapshot
    }

    fun performAutoScroll(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat().coerceAtLeast(320f)
        val height = metrics.heightPixels.toFloat().coerceAtLeast(480f)
        val centerX = width * 0.5f
        val centerY = height * 0.5f

        val path = Path()
        when (direction.lowercase()) {
            "up" -> {
                path.moveTo(centerX, height * 0.30f)
                path.lineTo(centerX, height * 0.78f)
            }
            "left" -> {
                path.moveTo(width * 0.80f, centerY)
                path.lineTo(width * 0.20f, centerY)
            }
            "right" -> {
                path.moveTo(width * 0.20f, centerY)
                path.lineTo(width * 0.80f, centerY)
            }
            else -> {
                // Default: scroll down (swipe finger upward)
                path.moveTo(centerX, height * 0.76f)
                path.lineTo(centerX, height * 0.26f)
            }
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 380L))
            .build()

        return dispatchGesture(gesture, null, null)
    }

    fun clickElementByLabel(label: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = label.trim().lowercase()
        if (target.isEmpty()) return false

        fun findMatch(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
            if (node == null || depth > 16) return null
            val nodeText = node.text?.toString()?.lowercase().orEmpty()
            val nodeDesc = node.contentDescription?.toString()?.lowercase().orEmpty()
            if (nodeText.contains(target) || nodeDesc.contains(target)) {
                return node
            }
            for (i in 0 until node.childCount) {
                val match = findMatch(node.getChild(i), depth + 1)
                if (match != null) return match
            }
            return null
        }

        var current = findMatch(root, 0) ?: return false
        var hops = 0
        while (!current.isClickable && current.parent != null && hops < 5) {
            current = current.parent
            hops++
        }
        return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    fun typeTextIntoField(text: String, fieldHint: String? = null): Boolean {
        val root = rootInActiveWindow ?: return false
        val hintLower = fieldHint?.trim()?.lowercase().orEmpty()

        fun findEditable(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
            if (node == null || depth > 16) return null
            if (node.isEditable) {
                if (hintLower.isEmpty()) return node
                val combined = "${node.text ?: ""} ${node.contentDescription ?: ""} ${node.hintText ?: ""}".lowercase()
                if (combined.contains(hintLower)) return node
            }
            for (i in 0 until node.childCount) {
                val found = findEditable(node.getChild(i), depth + 1)
                if (found != null) return found
            }
            return null
        }

        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        val targetNode = if (focused != null && focused.isEditable) {
            focused
        } else {
            findEditable(root, 0)
        } ?: return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun performGlobalNavigation(action: String): Boolean {
        val globalAction = when (action.lowercase()) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents", "recent", "apps" -> GLOBAL_ACTION_RECENTS
            "notifications", "shade" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> GLOBAL_ACTION_HOME
        }
        return performGlobalAction(globalAction)
    }

    companion object {
        @Volatile
        private var instance: JarvisAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _latestSnapshot = MutableStateFlow(ScreenSnapshot())
        val latestSnapshot: StateFlow<ScreenSnapshot> = _latestSnapshot.asStateFlow()

        fun current(): JarvisAccessibilityService? = instance
    }
}
