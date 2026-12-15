package com.slouka.app.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Instrumentation
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.StringRes
import org.junit.Assert.assertTrue

internal fun Instrumentation.clickLabel(@StringRes label: Int) {
    assertTrue(this.waitForLabel(label, clickable = true).performAction(AccessibilityNodeInfo.ACTION_CLICK))
}

internal fun Instrumentation.waitForLabel(@StringRes label: Int, clickable: Boolean = false): AccessibilityNodeInfo =
    this.waitForText(this.targetContext.getString(label), clickable)

internal fun Instrumentation.waitForText(text: String, clickable: Boolean = false): AccessibilityNodeInfo {
    val automation = this.uiAutomation
    automation.serviceInfo = automation.serviceInfo.apply {
        flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
    }
    val deadline = SystemClock.uptimeMillis() + 5_000L
    var visibleLabels: List<String>
    do {
        val nodes = automation.windows.asSequence().mapNotNull { it.root }.flatMap { it.descendants() }
            .filter { it.packageName == this.targetContext.packageName }.toList()
        val labels = nodes.asSequence().filter { it.text?.toString() == text || it.contentDescription?.toString() == text }
        val node = if (clickable) labels.flatMap { generateSequence(it) { parent -> parent.parent } }
            .firstOrNull { it.isClickable && it.isEnabled }
        else labels.firstOrNull()
        if (node != null) return node
        visibleLabels = nodes.mapNotNull { it.text?.toString() }
        SystemClock.sleep(50)
    } while (SystemClock.uptimeMillis() < deadline)
    error("Could not find $text. Visible nodes $visibleLabels")
}

private fun AccessibilityNodeInfo.descendants(): Sequence<AccessibilityNodeInfo> = sequence {
    yield(this@descendants)
    for (index in 0 until this@descendants.childCount) {
        this@descendants.getChild(index)?.let { yieldAll(it.descendants()) }
    }
}
