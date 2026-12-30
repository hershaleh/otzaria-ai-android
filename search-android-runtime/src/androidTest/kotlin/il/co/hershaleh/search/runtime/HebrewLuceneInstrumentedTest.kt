package il.co.hershaleh.search.runtime

import androidx.test.platform.app.InstrumentationRegistry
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
import org.gnit.lucenekmp.store.NIOFSDirectory
import okio.Path.Companion.toPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class HebrewLuceneInstrumentedTest {
    @Test
    fun createsAndSearchesHebrewIndexOnAndroidRuntime() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull("Android package context must be available", context)

        ByteBuffersDirectory().use { directory ->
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

                    val spellingQuery = requireNotNull(
                        QueryParser("text", queryAnalyzer).parse("אימא")
                    )
                    val spellingHits = searcher.search(spellingQuery, 10)
                    assertEquals(1L, spellingHits.totalHits.value)

                    val typoQuery = requireNotNull(
                        QueryParser("text", queryAnalyzer).parse("אנצקלופדיה")
                    )
                    val typoHits = searcher.search(typoQuery, 10)
                    assertEquals(1L, typoHits.totalHits.value)

                    val stored = searcher.storedFields().document(spellingHits.scoreDocs.single().doc)
                    assertEquals("10", stored.get("book_id"))
                    assertEquals("101", stored.get("line_id"))
                }
            } finally {
                queryAnalyzer.close()
                indexAnalyzer.close()
            }
        }
    }

    @Test
    fun persistsIndexToAppFilesAndReopensIt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val indexPath = File(context.filesDir, "lucene-persistent-probe")
        indexPath.deleteRecursively()

        val indexAnalyzer = HebrewIndexingAnalyzer()
        val queryAnalyzer = HebrewQueryAnalyzer()
        try {
            NIOFSDirectory(indexPath.absolutePath.toPath()).use { directory ->
                IndexWriter(directory, IndexWriterConfig(indexAnalyzer)).use { writer ->
                    val document = Document().apply {
                        add(StringField("book_id", "42", Field.Store.YES))
                        add(StringField("line_id", "4207", Field.Store.YES))
                        add(TextField("text", "תלמוד תורה וחיפוש בספרי קודש", Field.Store.NO))
                    }
                    writer.addDocument(document)
                    writer.commit()
                }
                assertNotNull("Lucene index files should be written", directory.listAll().firstOrNull())
            }

            // A fresh Directory instance proves the index can be reopened from app-private storage.
            NIOFSDirectory(indexPath.absolutePath.toPath()).use { reopened ->
                DirectoryReader.open(reopened).use { reader ->
                    val query = requireNotNull(
                        QueryParser("text", queryAnalyzer).parse("תלמוד")
                    )
                    val hits = IndexSearcher(reader).search(query, 10)
                    assertEquals(1L, hits.totalHits.value)
                    val stored = IndexSearcher(reader).storedFields().document(hits.scoreDocs.single().doc)
                    assertEquals("42", stored.get("book_id"))
                    assertEquals("4207", stored.get("line_id"))
                }
            }
        } finally {
            queryAnalyzer.close()
            indexAnalyzer.close()
            indexPath.deleteRecursively()
        }
    }
}
