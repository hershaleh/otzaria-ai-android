package il.co.hershaleh.search

import org.gnit.lucenekmp.analysis.he.HebrewIndexingAnalyzer
import org.gnit.lucenekmp.analysis.he.HebrewQueryAnalyzer
import org.gnit.lucenekmp.document.Document
import org.gnit.lucenekmp.document.Field
import org.gnit.lucenekmp.document.StringField
import org.gnit.lucenekmp.document.TextField
import org.gnit.lucenekmp.index.DirectoryReader
import org.gnit.lucenekmp.index.IndexWriter
import org.gnit.lucenekmp.index.IndexWriterConfig
import org.gnit.lucenekmp.queryparser.classic.QueryParser
import org.gnit.lucenekmp.search.IndexSearcher
import org.gnit.lucenekmp.store.ByteBuffersDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HebrewLuceneSmokeTest {
    @Test
    fun indexesAndFindsHebrewSpellingVariantsWithMorphology() {
        val directory = ByteBuffersDirectory()
        val indexAnalyzer = HebrewIndexingAnalyzer()
        val queryAnalyzer = HebrewQueryAnalyzer()

        try {
            IndexWriter(directory, IndexWriterConfig(indexAnalyzer)).use { writer ->
                val document = Document().apply {
                    add(StringField("book_id", "10", Field.Store.YES))
                    add(StringField("line_id", "101", Field.Store.YES))
                    add(TextField("text", "אמא אנציקלופדיה", Field.Store.NO))
                }
                writer.addDocument(document)
            }

            DirectoryReader.open(directory).use { reader ->
                val searcher = IndexSearcher(reader)

                val spellingVariant = requireNotNull(QueryParser("text", queryAnalyzer).parse("אימא"))
                val spellingHits = searcher.search(spellingVariant, 10)
                assertEquals(1L, spellingHits.totalHits.value)

                val typoVariant = requireNotNull(QueryParser("text", queryAnalyzer).parse("אנצקלופדיה"))
                val typoHits = searcher.search(typoVariant, 10)
                assertEquals(1L, typoHits.totalHits.value)

                val stored = searcher.storedFields().document(spellingHits.scoreDocs.single().doc)
                assertEquals("10", stored.get("book_id"))
                assertEquals("101", stored.get("line_id"))
                assertTrue(directory.listAll().isNotEmpty())
            }
        } finally {
            queryAnalyzer.close()
            indexAnalyzer.close()
            directory.close()
        }
    }
}
