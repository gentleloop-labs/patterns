// The Flutter half of the Android round trip (android-native/scripts/compat-check.sh).
//
// The native Android app took the database Flutter wrote (apple/Fixtures/flutter/v10.db),
// edited it through its own repository and wrote apple/Fixtures/android-out/. These tests read
// those files with Flutter's real data code, proving a Flutter build installed over the native
// app keeps working, and that a native backup restores in Flutter. Skipped when the files
// have not been generated.
import 'dart:convert';
import 'dart:io';

import 'package:archive/archive.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:patterns/database/db_helper.dart';
import 'package:patterns/models/models.dart';
import 'package:patterns/services/material_file_store.dart';
import 'package:patterns/widgets/rich_journal.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

final _androidOutDir = Directory('apple/Fixtures/android-out');

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  setUpAll(sqfliteFfiInit);

  final androidDb = File('${_androidOutDir.path}/android.db');
  final present = androidDb.existsSync();

  late Directory temp;
  setUp(() async {
    temp = await Directory.systemTemp.createTemp('patterns-android-out-');
  });
  tearDown(() async {
    await DbHelper.resetDatabaseAfterTesting();
    MaterialFileStore.configureForTesting(null);
    await temp.delete(recursive: true);
  });

  Future<DbHelper> openCopy() async {
    final copy = '${temp.path}/android.db';
    await androidDb.copy(copy);
    await DbHelper.configureDatabaseForTesting(
      factory: databaseFactoryFfi,
      path: copy,
    );
    return DbHelper.instance;
  }

  group('native Android -> Flutter', () {
    test(
      'Flutter opens the database native edited and reads every row',
      () async {
        final helper = await openCopy();
        final db = await helper.database;
        expect(await db.getVersion(), 10);

        // Every typed getter parses every row native wrote or changed.
        final journal = await helper.getJournalEntries();
        expect(await helper.getOcdEntries(), isNotEmpty);
        await helper.getDelaySessions();
        await helper.getActiveErpExercisePlans();
        await helper.getErpExerciseSessions();
        await helper.getActiveExposureHierarchies();
        final steps = await helper.getExposureSteps();
        await helper.getResponsePreventionLogs();
        await helper.getUrgeSurfSessions();
        await helper.getProgramEnrollments();
        await helper.getProgramTaskProgress();
        await helper.getBehavioralExperiments();
        await helper.getExposureReflections();
        final plans = await helper.getActionPlans();
        await helper.getImplementationIntentions();
        await helper.getUncertaintyLogs();
        await helper.getExposureMaterials();
        await helper.getYbocsAssessments();

        final expected = jsonDecode(
          await File(
            '${_androidOutDir.path}/android.expected.json',
          ).readAsString(),
        );
        expect(jsonDecode(await helper.exportAll()), expected);

        // Native's journal text reads the same in Flutter's editor code.
        final rich = journal.singleWhere((e) => e.date == '2026-12-05');
        expect(
          plainTextFromStored(rich.content),
          'Written on Android ✓ 日本語 "quotes"\nA step',
        );
        expect(
          richRunsFromStored(
            rich.content,
          ).any((r) => r.text == 'Android' && r.bold),
          isTrue,
        );
        final plain = journal.singleWhere((e) => e.date == '2026-12-04');
        expect(plainTextFromStored(plain.content), 'plain');

        // Native's ladder numbering and completed flags read as Flutter expects.
        final ladder = steps
            .where(
              (s) =>
                  s.description == 'Look' ||
                  s.description == 'Touch' ||
                  s.description == 'Hold',
            )
            .toList();
        expect(ladder.map((s) => s.orderIndex), [0, 1, 2]);
        expect(ladder.first.status, ExposureStepStatus.completed);
        expect(plans.first.completed, isTrue);
      },
      skip: !present,
    );

    test('Flutter keeps writing to the database after native', () async {
      final helper = await openCopy();
      await helper.upsertJournalEntry(
        JournalEntry(
          date: '2026-12-05',
          content: '[{"insert":"Back in Flutter\\n"}]',
          createdAt: DateTime.now(),
          updatedAt: DateTime.now(),
        ),
      );
      final entries = await helper.getJournalEntries();
      expect(entries.where((e) => e.date == '2026-12-05'), hasLength(1));
      expect(
        DbHelper.previewBackup(await helper.exportAll()).journalCount,
        entries.length,
      );
    }, skip: !present);

    test(
      'Flutter restores the backup bundle native exported, media included',
      () async {
        final zip = await File(
          '${_androidOutDir.path}/android-backup.zip',
        ).readAsBytes();
        final archive = ZipDecoder().decodeBytes(zip);
        final data = utf8.decode(
          archive.files.firstWhere((f) => f.name == 'data.json').content
              as List<int>,
        );
        final tape = archive.files.singleWhere(
          (f) => f.name.startsWith('materials/'),
        );

        MaterialFileStore.configureForTesting('${temp.path}/support');
        await DbHelper.configureDatabaseForTesting(
          factory: databaseFactoryFfi,
          path: '${temp.path}/restored.db',
        );
        expect(DbHelper.previewBundle(zip).journalCount, greaterThan(0));
        await DbHelper.instance.importBundle(zip);
        expect(
          jsonDecode(await DbHelper.instance.exportAll()),
          jsonDecode(data),
        );

        final restored = await MaterialFileStore.resolve(
          tape.name.substring('materials/'.length),
        );
        expect(await restored.readAsBytes(), tape.content as List<int>);
      },
      skip: !present,
    );
  });
}
