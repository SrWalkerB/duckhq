package dev.srwalkerb.duckhq.data.metadata

import org.junit.Assert.assertEquals
import org.junit.Test

class NaturalOrderTest {
    @Test
    fun ordenaPaginasDoCbzDeExemplo() {
        val names = listOf(
            "Secret Wars (2015-) 001-010.jpg",
            "Secret Wars (2015-) 001-000b.jpg",
            "Secret Wars (2015-) 001-002.jpg",
            "Secret Wars (2015-) 001-000.jpg",
            "Secret Wars (2015-) 001-000a.jpg",
            "Secret Wars (2015-) 001-001.jpg",
        )
        assertEquals(
            listOf(
                "Secret Wars (2015-) 001-000.jpg",
                "Secret Wars (2015-) 001-000a.jpg",
                "Secret Wars (2015-) 001-000b.jpg",
                "Secret Wars (2015-) 001-001.jpg",
                "Secret Wars (2015-) 001-002.jpg",
                "Secret Wars (2015-) 001-010.jpg",
            ),
            names.sortedWith(NaturalOrder),
        )
    }

    @Test
    fun numerosSemZeroAEsquerda() {
        assertEquals(listOf("p1.jpg", "p2.jpg", "p10.jpg"), listOf("p10.jpg", "p2.jpg", "p1.jpg").sortedWith(NaturalOrder))
    }
}
