package com.yusufpolat.target.data.imports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AndroidXlsxDecoderSheetTest {

    @Test
    fun `xlsx zip içinden hücreler okunur`() {
        val bytes = buildMinimalXlsx()
        val rows = AndroidXlsxDecoder.toTableRows(bytes)
        assertTrue(rows.size >= 2)
        assertEquals("Tarih", rows[0][0])
        assertEquals("Sabah Odak", rows[0][1])
        assertEquals("12.04.2026", rows[1][0])
        assertEquals("Lin. Regresyon Ödevi", rows[1][1])
    }

  private fun buildMinimalXlsx(): ByteArray {
        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                <row r="1">
                  <c r="A1" t="s"><v>0</v></c>
                  <c r="B1" t="s"><v>1</v></c>
                </row>
                <row r="2">
                  <c r="A2" t="inlineStr"><is><t>12.04.2026</t></is></c>
                  <c r="B2" t="inlineStr"><is><t>Lin. Regresyon Ödevi</t></is></c>
                </row>
              </sheetData>
            </worksheet>
        """.trimIndent()
        val sstXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <si><t>Tarih</t></si>
              <si><t>Sabah Odak</t></si>
            </sst>
        """.trimIndent()
        val baos = java.io.ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zip.write(sstXml.toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(sheetXml.toByteArray())
            zip.closeEntry()
        }
        return baos.toByteArray()
    }
}
