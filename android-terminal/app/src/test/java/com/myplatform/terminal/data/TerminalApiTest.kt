package com.myplatform.terminal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class TerminalApiTest {

    @Test
    fun normalizesTheBackendUrl() {
        assertEquals("https://myplatform-demo.onrender.com/", BackendUrl.normalize("https://myplatform-demo.onrender.com"))
        assertEquals("http://10.0.2.2:8080/", BackendUrl.normalize(" http://10.0.2.2:8080/ "))
        assertEquals("https://host.test/demo/", BackendUrl.normalize("https://host.test/demo"))
        assertNull(BackendUrl.normalize("myplatform-demo.onrender.com"))
        assertNull(BackendUrl.normalize("ftp://host.test"))
        assertNull(BackendUrl.normalize(""))
    }

    @Test
    fun keepsTheApisOfAUrl() {
        val factory = TerminalApiFactory()
        val apis = factory.apis("https://backend.test")
        assertSame(apis, factory.apis("https://backend.test/"))
        assertNotSame(apis, factory.apis("http://10.0.2.2:8080"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesWhatIsNotAUrl() {
        TerminalApiFactory().apis("backend")
    }
}
