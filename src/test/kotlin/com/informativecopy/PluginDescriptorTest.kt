package com.informativecopy

import com.informativecopy.provider.ContextCopyProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import javax.xml.parsers.DocumentBuilderFactory

class PluginDescriptorTest {

    @Test
    fun `plugin xml extension point qualifiedName matches EP_NAME and extension namespaces`() {
        val pluginXmlStream = javaClass.classLoader.getResourceAsStream("META-INF/plugin.xml")
            ?: error("META-INF/plugin.xml not found on classpath")
        val gitXmlStream = javaClass.classLoader.getResourceAsStream("META-INF/informative-copy-git.xml")
            ?: error("META-INF/informative-copy-git.xml not found on classpath")

        val factory = DocumentBuilderFactory.newInstance()
        val pluginDoc = factory.newDocumentBuilder().parse(pluginXmlStream)
        val gitDoc = factory.newDocumentBuilder().parse(gitXmlStream)

        val epNodes = pluginDoc.getElementsByTagName("extensionPoint")
        assertEquals(1, epNodes.length)
        val epElement = epNodes.item(0) as org.w3c.dom.Element
        val qualifiedName = epElement.getAttribute("qualifiedName")

        assertEquals(ContextCopyProvider.EP_NAME.name, qualifiedName)

        val expectedNs = qualifiedName.substringBeforeLast('.')
        val expectedLocalName = qualifiedName.substringAfterLast('.')

        val pluginProviders = pluginDoc.getElementsByTagName(expectedLocalName)
        assertTrue(pluginProviders.length >= 6, "Expected core providers to be registered")
        val pluginExtensionsEl = pluginProviders.item(0).parentNode as org.w3c.dom.Element
        assertEquals(expectedNs, pluginExtensionsEl.getAttribute("defaultExtensionNs"))

        val gitProviders = gitDoc.getElementsByTagName(expectedLocalName)
        assertEquals(1, gitProviders.length, "Expected GitLogCommitCopyProvider to be registered")
        val gitExtensionsEl = gitProviders.item(0).parentNode as org.w3c.dom.Element
        assertEquals(expectedNs, gitExtensionsEl.getAttribute("defaultExtensionNs"))
    }
}
