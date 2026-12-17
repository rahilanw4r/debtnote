package com.bootscreen.debtnote.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestPrivacyTest {
    @Test
    fun appManifestExplicitlyRemovesNetworkPermissions() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val document = factory.newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
        val permissions = document.getElementsByTagName("uses-permission")
        val networkPermissions = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE"
        )
        val found = mutableSetOf<String>()

        for (index in 0 until permissions.length) {
            val element = permissions.item(index) as Element
            val name = element.getAttributeNS(
                "http://schemas.android.com/apk/res/android",
                "name"
            )
            if (name in networkPermissions) {
                found += name
                assertEquals(
                    "Network permissions must be removed during manifest merging.",
                    "remove",
                    element.getAttributeNS("http://schemas.android.com/tools", "node")
                )
            }
        }

        assertTrue("Both network permissions must be explicitly stripped.", found.containsAll(networkPermissions))
    }
}
