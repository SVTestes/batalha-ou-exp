package com.batalhaouexp.app.ocr

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorSombrosoTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test fun iconeDaBolsa() {
        assertTrue(DetectorSombroso.eIconeDaBolsa(rgb(208, 168, 236)))  // chama lilás
        assertFalse(DetectorSombroso.eIconeDaBolsa(rgb(180, 90, 200)))  // Kyogre shiny / Nidoking
        assertFalse(DetectorSombroso.eIconeDaBolsa(rgb(160, 125, 190))) // Ambipom (mais escuro)
        assertFalse(DetectorSombroso.eIconeDaBolsa(rgb(232, 246, 236))) // fundo da bolsa
    }

    @Test fun chamaDaTela() {
        assertTrue(DetectorSombroso.eChamaDaTela(rgb(70, 40, 190)))     // chama roxa
        assertFalse(DetectorSombroso.eChamaDaTela(rgb(6, 10, 56)))      // fundo noturno normal
        assertFalse(DetectorSombroso.eChamaDaTela(rgb(120, 180, 240)))  // céu de dia
    }

    @Test fun areaDoIcone() {
        val nome = LinhaLida("Pineco", 40, 120, 1880, 240, 1925)
        assertArrayEquals(intArrayOf(28, 1736, 151, 1872), DetectorSombroso.areaDoIcone(nome, 1080, 2520))
    }
}
