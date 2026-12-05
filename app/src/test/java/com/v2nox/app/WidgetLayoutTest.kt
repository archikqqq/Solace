package com.v2nox.app

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class WidgetLayoutTest {
    private val resources = generateSequence(File(requireNotNull(System.getProperty("user.dir")))) { it.parentFile }
        .map { File(it, "app/src/main/res") }.first { it.isDirectory }
    private val android = "http://schemas.android.com/apk/res/android"

    @Test fun allWidgetViewsAreRemoteViewsCompatible() {
        val allowed = setOf("LinearLayout", "FrameLayout", "TextView", "Button", "ImageView", "ImageButton")
        layouts().forEach { root ->
            elements(root).forEach { assertTrue("Unsupported widget view: ${it.tagName}", it.tagName in allowed) }
        }
    }

    @Test fun eachSizeHasStatusServerProtocolAndAccessibleAction() {
        layouts().forEach { root ->
            val byId = elements(root).associateBy { it.getAttributeNS(android, "id") }
            listOf("widget_root", "widget_title", "widget_status", "widget_server", "widget_protocol", "widget_power").forEach {
                assertTrue("Missing widget ID $it", byId.containsKey("@+id/$it"))
            }
            val button = requireNotNull(byId["@+id/widget_power"])
            assertEquals("Button", button.tagName)
            assertTrue(button.getAttributeNS(android, "layout_height").removeSuffix("dp").toInt() >= 48)
            assertTrue(button.hasAttributeNS(android, "contentDescription"))
        }
    }

    @Test fun containersKeepTwentyFourDpCornersInEveryState() {
        listOf("widget_container", "widget_container_active", "widget_container_busy").forEach {
            val corners = xml("drawable/$it.xml").getElementsByTagName("corners").item(0) as Element
            assertEquals("24dp", corners.getAttributeNS(android, "radius"))
        }
    }

    @Test fun minimumResizeHeightProtectsVerticalContent() {
        val info = xml("xml/solace_widget_info.xml")
        assertEquals("180dp", info.getAttributeNS(android, "minResizeHeight"))
        assertEquals("horizontal|vertical", info.getAttributeNS(android, "resizeMode"))
    }

    private fun layouts() = listOf(xml("layout/solace_widget.xml"), xml("layout/solace_widget_wide.xml"))

    private fun elements(root: Element): List<Element> {
        val children = root.getElementsByTagName("*")
        return listOf(root) + (0 until children.length).map { children.item(it) as Element }
    }

    private fun xml(path: String): Element = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = true }.newDocumentBuilder().parse(File(resources, path)).documentElement
}
