import 'package:sqlite3/sqlite3.dart';

/// A minimal, read-only reader for the official Otzaria SQLite schema.
///
/// The reader deliberately does not depend on Otzaria's private app storage.
/// The caller supplies a path to a database file selected or installed by the
/// user. The database is opened read-only so this app cannot alter the library.
class OtzariaLibraryReader {
  OtzariaLibraryReader.fromDatabase(Database database) : _database = database {
    _validateSchema();
  }

  factory OtzariaLibraryReader.open(String databasePath) {
    final database = sqlite3.open(databasePath, mode: OpenMode.readOnly);
    try {
      return OtzariaLibraryReader.fromDatabase(database);
    } catch (_) {
      database.dispose();
      rethrow;
    }
  }

  final Database _database;
  bool _closed = false;

  /// Values from the optional schema_meta table, without assuming key names.
  Map<String, String> get schemaMetadata {
    _ensureOpen();
    if (!_tableExists('schema_meta')) return const {};
    final rows = _database.select(
      'SELECT key, value FROM schema_meta ORDER BY key',
    );
    return {
      for (final row in rows) row['key'] as String: row['value'] as String,
    };
  }

  int get bookCount {
    _ensureOpen();
    return _database.select('SELECT COUNT(*) AS count FROM book').first['count']
        as int;
  }

  int get lineCount {
    _ensureOpen();
    return _database.select('SELECT COUNT(*) AS count FROM line').first['count']
        as int;
  }

  List<OtzariaBook> searchBooksByTitle(String query, {int limit = 30}) {
    _ensureOpen();
    final term = query.trim();
    if (term.isEmpty) return const [];
    if (limit < 1 || limit > 500) {
      throw ArgumentError.value(limit, 'limit', 'Must be between 1 and 500');
    }
    final rows = _database.select(
      '''
      SELECT id, title, heRef, categoryId, totalLines
      FROM book
      WHERE instr(title, ?) > 0
      ORDER BY orderIndex, title
      LIMIT ?
      ''',
      [term, limit],
    );
    return rows.map(OtzariaBook.fromRow).toList(growable: false);
  }

  OtzariaBook? getBook(int bookId) {
    _ensureOpen();
    final rows = _database.select(
      '''
      SELECT id, title, heRef, categoryId, totalLines
      FROM book WHERE id = ? LIMIT 1
      ''',
      [bookId],
    );
    return rows.isEmpty ? null : OtzariaBook.fromRow(rows.first);
  }

  /// Reads lines in the source book's stable lineIndex order.
  List<OtzariaLine> getLines(
    int bookId, {
    int offset = 0,
    int limit = 100,
  }) {
    _ensureOpen();
    if (offset < 0) throw ArgumentError.value(offset, 'offset');
    if (limit < 1 || limit > 2000) {
      throw ArgumentError.value(limit, 'limit', 'Must be between 1 and 2000');
    }
    final rows = _database.select(
      '''
      SELECT id, bookId, lineIndex, content, heRef, tocEntryId
      FROM line
      WHERE bookId = ?
      ORDER BY lineIndex
      LIMIT ? OFFSET ?
      ''',
      [bookId, limit, offset],
    );
    return rows.map(OtzariaLine.fromRow).toList(growable: false);
  }

  /// Reads the book's table of contents and its linked line positions.
  List<OtzariaTocEntry> getTableOfContents(int bookId) {
    _ensureOpen();
    final rows = _database.select(
      '''
      SELECT t.id, t.parentId, t.level, tt.text,
             t.lineId, l.lineIndex
      FROM tocEntry AS t
      JOIN tocText AS tt ON tt.id = t.textId
      LEFT JOIN line AS l ON l.id = t.lineId
      WHERE t.bookId = ?
      ORDER BY t.id
      ''',
      [bookId],
    );
    return rows.map(OtzariaTocEntry.fromRow).toList(growable: false);
  }

  void _validateSchema() {
    final required = <String, Set<String>>{
      'book': {'id', 'title', 'categoryId', 'totalLines', 'orderIndex'},
      'line': {'id', 'bookId', 'lineIndex', 'content', 'heRef', 'tocEntryId'},
      'category': {'id', 'title'},
      'tocEntry': {'id', 'bookId', 'parentId', 'textId', 'level', 'lineId'},
      'tocText': {'id', 'text'},
    };
    for (final entry in required.entries) {
      if (!_tableExists(entry.key)) {
        throw FormatException(
          'This is not a supported Otzaria database: missing table '
          '${entry.key}.',
        );
      }
      final missing = entry.value.difference(_tableColumns(entry.key));
      if (missing.isNotEmpty) {
        throw FormatException(
          'Unsupported Otzaria schema: table ${entry.key} is missing '
          'columns: ${missing.join(', ')}.',
        );
      }
    }
  }

  bool _tableExists(String table) => _database.select(
        "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
        [table],
      ).isNotEmpty;

  Set<String> _tableColumns(String table) => _database
      .select('PRAGMA table_info("$table")')
      .map((row) => row['name'] as String)
      .toSet();

  void _ensureOpen() {
    if (_closed) throw StateError('OtzariaLibraryReader is closed.');
  }

  void close() {
    if (_closed) return;
    _closed = true;
    _database.dispose();
  }
}

class OtzariaBook {
  const OtzariaBook({
    required this.id,
    required this.title,
    required this.categoryId,
    required this.totalLines,
    this.heRef,
  });

  final int id;
  final String title;
  final int categoryId;
  final int totalLines;
  final String? heRef;

  factory OtzariaBook.fromRow(Row row) => OtzariaBook(
        id: row['id'] as int,
        title: row['title'] as String,
        categoryId: row['categoryId'] as int,
        totalLines: row['totalLines'] as int,
        heRef: row['heRef'] as String?,
      );
}

class OtzariaLine {
  const OtzariaLine({
    required this.id,
    required this.bookId,
    required this.lineIndex,
    required this.content,
    this.heRef,
    this.tocEntryId,
  });

  final int id;
  final int bookId;
  final int lineIndex;
  final String content;
  final String? heRef;
  final int? tocEntryId;

  factory OtzariaLine.fromRow(Row row) => OtzariaLine(
        id: row['id'] as int,
        bookId: row['bookId'] as int,
        lineIndex: row['lineIndex'] as int,
        content: row['content'] as String,
        heRef: row['heRef'] as String?,
        tocEntryId: row['tocEntryId'] as int?,
      );
}

class OtzariaTocEntry {
  const OtzariaTocEntry({
    required this.id,
    required this.level,
    required this.text,
    this.parentId,
    this.lineId,
    this.lineIndex,
  });

  final int id;
  final int level;
  final String text;
  final int? parentId;
  final int? lineId;
  final int? lineIndex;

  factory OtzariaTocEntry.fromRow(Row row) => OtzariaTocEntry(
        id: row['id'] as int,
        level: row['level'] as int,
        text: row['text'] as String,
        parentId: row['parentId'] as int?,
        lineId: row['lineId'] as int?,
        lineIndex: row['lineIndex'] as int?,
      );
}
