package dev.srwalkerb.duckhq.data.metadata

import org.junit.Assert.assertEquals
import org.junit.Test

class FilenameParserTest {
    private fun check(name: String, series: String, number: String?, year: Int?, group: String? = null) {
        val p = FilenameParser.parse(name)
        assertEquals("série de $name", series, p.series)
        assertEquals("número de $name", number, p.number)
        assertEquals("ano de $name", year, p.year)
        assertEquals("grupo de $name", group, p.group)
    }

    @Test fun multiversoHq() = check("[MultiversoHQ.com]Guerras_Secretas_01[2015].cbz", "Guerras Secretas", "1", 2015, "MultiversoHQ.com")
    @Test fun numeroComZerosEAnoEntreParenteses() = check("Patrulha Omega 012 (2021).cbr", "Patrulha Omega", "12", 2021)
    @Test fun hifenAntesDoNumero() = check("Ruido Branco - 03.pdf", "Ruido Branco", "3", null)
    @Test fun tudoMinusculoComUnderline() = check("noite_vermelha_06.cbz", "Noite Vermelha", "6", null)
    @Test fun hashtagEGrupoNoFim() = check("Saga #54 (2018) (Digital) (Zone-Empire).cbz", "Saga", "54", 2018, "Zone-Empire")
    @Test fun capitulo() = check("One Piece Cap 1050.cbz", "One Piece", "1050", null)
    @Test fun pontosComoSeparador() = check("Batman.Vol.3.045.cbz", "Batman Vol 3", "45", null)
    @Test fun numeroDecimal() = check("Spawn #12.5.cbz", "Spawn", "12.5", null)
    @Test fun semNumero() = check("Maus.pdf", "Maus", null, null)
    @Test fun anoSoltoNoFim() = check("Batman 1989.cbz", "Batman", null, 1989)
}
