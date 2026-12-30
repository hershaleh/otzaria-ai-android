import 'package:flutter_test/flutter_test.dart';
import 'package:otzaria_ai/main.dart';

void main() {
  testWidgets('shows the Hebrew home screen', (tester) async {
    await tester.pumpWidget(const OtzariaAiApp());

    expect(find.text('אוצריא AI'), findsOneWidget);
    expect(find.text('לומדים מתוך המקורות'), findsOneWidget);
    expect(find.text('חפש והשב'), findsOneWidget);
  });
}
