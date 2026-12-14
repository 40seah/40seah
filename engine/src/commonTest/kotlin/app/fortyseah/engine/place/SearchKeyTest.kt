package app.fortyseah.engine.place

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchKeyTest {
    @Test
    fun foldsCasePunctuationAndMarks() {
        assertEquals("coeur dalene", SearchKey.normalize("Coeur d'Alene"))
        assertEquals("wilkes bare", SearchKey.normalize("  Wilkes-Barre "))
        assertEquals("são paulo", SearchKey.normalize("SÃO  PAULO"))
        assertEquals("בני ברק", SearchKey.normalize("בְּנֵי בְּרַק"))
        assertEquals("תא", SearchKey.normalize("ת״א"))
        assertEquals("", SearchKey.normalize(" ,.- "))
    }

    @Test
    fun spellingsThatDoubleLettersMatch() {
        assertEquals(SearchKey.normalize("Maale Adumim"), SearchKey.normalize("Ma‘ale Adummim"))
        assertEquals(SearchKey.normalize("Beitar Ilit"), SearchKey.normalize("Beitar Illit"))
        assertEquals("a a", SearchKey.normalize("a-a"))
    }
}
