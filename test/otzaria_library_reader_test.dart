import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:otzaria_ai/data/otzaria_library_reader.dart';
import 'package:sqlite3/sqlite3.dart';

void main() {
  late Database database;
  late OtzariaLibraryReader reader;

  setUp(() {
    database = sqlite3.openInMemory();
    // This is the pinned, unmodified Database.sq from Otzaria/SeforimLibrary.
    database.execute(
      File('test/fixtures/otzaria_database_schema.sql').readAsStringSync(),
    );
    database.execute('PRAGMA foreign_keys = ON');

    database.execute(
      "INSERT INTO category(id, title, level, orderIndex) "
      "VALUES (1, 'תנ״ך', 0, 1)",
    );
    database.execute("INSERT INTO source(id, name) VALUES (1, 'Otzaria')");
    database.execute(
      "INSERT INTO book(id, categoryId, sourceId, title, heRef, totalLines, orderIndex) "
      "VALUES (10, 1, 1, 'בראשית', 'בראשית', 2, 1)",
    );
    database.execute(
      "INSERT INTO line(id, bookId, lineIndex, content, heRef) "
      "VALUES (101, 10, 0, 'בראשית ברא אלהים', 'בראשית א א')",
    );
    database.execute(
      "INSERT INTO line(id, bookId, lineIndex, content, heRef) "
      "VALUES (102, 10, 1, 'והארץ היתה תהו ובהו', 'בראשית א ב')",
    );
    database.execute("INSERT INTO tocText(id, text) VALUES (5, 'פרק א')");
    database.execute(
      "INSERT INTO tocEntry(id, bookId, textId, level, lineId) "
      "VALUES (7, 10, 5, 0, 101)",
    );
    reader = OtzariaLibraryReader.fromDatabase(database);
  });

  tearDown(() => reader.close());

  test('opens the complete official schema and reads metadata and counts', () {
    expect(reader.schemaMetadata, isEmpty);
    expect(reader.bookCount, 1);
    expect(reader.lineCount, 2);
  });

  test('searches a Hebrew title and loads a book by id', () {
    final matches = reader.searchBooksByTitle('בראש');
    expect(matches, hasLength(1));
    expect(matches.single.id, 10);
    expect(matches.single.title, 'בראשית');
    expect(reader.getBook(10)?.heRef, 'בראשית');
    expect(reader.getBook(999), isNull);
  });

  test('returns lines in lineIndex order with exact references', () {
    final first = reader.getLines(10, limit: 1).single;
    expect(first.content, 'בראשית ברא אלהים');
    expect(first.heRef, 'בראשית א א');
    expect(first.lineIndex, 0);
    expect(reader.getLines(10, offset: 1).single.heRef, 'בראשית א ב');
  });

  test('joins TOC text and linked line position', () {
    final entry = reader.getTableOfContents(10).single;
    expect(entry.text, 'פרק א');
    expect(entry.lineId, 101);
    expect(entry.lineIndex, 0);
  });

  test('rejects databases missing required Otzaria tables', () {
    final empty = sqlite3.openInMemory();
    expect(
      () => OtzariaLibraryReader.fromDatabase(empty),
      throwsA(isA<FormatException>()),
    );
    empty.dispose();
  });
}
