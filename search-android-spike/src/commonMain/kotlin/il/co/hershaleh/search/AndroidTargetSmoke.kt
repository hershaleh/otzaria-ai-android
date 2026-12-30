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

/**
 * Compile-time Android-target probe. Runtime execution is tested separately on an emulator.
 */
object AndroidTargetSmoke {
    fun indexAndSearchHebrew(): Int {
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
                val query = requireNotNull(QueryParser("text", queryAnalyzer).parse("אימא"))
                return IndexSearcher(reader).search(query, 10).totalHits.value.toInt()
            }
        } finally {
            queryAnalyzer.close()
            indexAnalyzer.close()
            directory.close()
        }
    }
}
