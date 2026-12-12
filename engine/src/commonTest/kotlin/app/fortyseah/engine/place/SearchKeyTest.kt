package app.fortyseah.engine.place

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchKeyTest {
    @Test
    fun foldsCasePunctuationAndMarks() {
        assertEquals("coeur dalene", SearchKey.normalize("Coeur d'Alene"))
        assertEquals("wilkes barre", SearchKey.normalize("  Wilkes-Barre "))
        assertEquals("são paulo", SearchKey.normalize("SÃO  PAULO"))
        assertEquals("בני ברק", SearchKey.normalize("בְּנֵי בְּרַק"))
        assertEquals("תא", SearchKey.normalize("ת״א"))
        assertEquals("", SearchKey.normalize(" ,.- "))
    }
}
