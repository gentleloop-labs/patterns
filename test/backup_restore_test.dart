import 'dart:convert';
import 'dart:io';
import 'dart:typed_data';

import 'package:archive/archive.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:patterns/database/db_helper.dart';
import 'package:patterns/services/material_file_store.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

/// Security behaviour of backup export and restore (audit 2026-11-25):
/// filenames stay inside the materials folder, a restore replaces media
/// rather than merging with it, a failed restore changes nothing, and
/// exports carry only media the records reference.
void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  late Directory support;

  setUpAll(sqfliteFfiInit);

  setUp(() async {
    support = await Directory.systemTemp.createTemp('patterns-backup-');
    MaterialFileStore.configureForTesting(support.path);
    await DbHelper.configureDatabaseForTesting(
      factory: databaseFactoryFfi,
      path: '${support.path}/patterns.db',
    );
  });

  tearDown(() async {
    await DbHelper.resetDatabaseAfterTesting();
    MaterialFileStore.configureForTesting(null);
    await support.delete(recursive: true);
  });

  Directory materialsDir() => Directory('${support.path}/materials');

  Set<String> storedNames() => materialsDir().existsSync()
      ? materialsDir()
            .listSync()
            .whereType<File>()
            .map((f) => f.uri.pathSegments.last)
            .toSet()
      : <String>{};

  Map<String, dynamic> backup({List<String> fileNames = const []}) => {
    'schema_version': 10,
    'exposure_materials': [
      for (final name in fileNames)
        {
          'type': 1,
          'title': 'Loop tape $name',
          'text': null,
          'url': null,
          'file_name': name,
          'linked_hierarchy_id': null,
          'linked_step_id': null,
          'created_at': '2026-11-01T10:00:00.000',
        },
    ],
  };

  Uint8List zip(Map<String, dynamic> data, Map<String, List<int>> files) {
    final archive = Archive();
    final json = utf8.encode(jsonEncode(data));
    archive.addFile(ArchiveFile('data.json', json.length, json));
    for (final entry in files.entries) {
      archive.addFile(
        ArchiveFile(entry.key, entry.value.length, entry.value),
      );
    }
    return Uint8List.fromList(ZipEncoder().encode(archive)!);
  }

  Future<void> seedOldInstall() async {
    await DbHelper.instance.importBundle(
      zip(backup(fileNames: ['m_old.m4a']), {
        'materials/m_old.m4a': utf8.encode('OLD-PRIVATE-AUDIO'),
      }),
    );
    // A stray, unreferenced file, as an older build could leave behind.
    await MaterialFileStore.writeBytes('m_orphan.jpg', [1, 2, 3]);
    expect(storedNames(), {'m_old.m4a', 'm_orphan.jpg'});
  }

  group('filename containment', () {
    test('unsafe names are refused by the store', () async {
      for (final name in ['', '.', '..', '../x', 'a/b', r'a\b', 'a\u0000b']) {
        expect(MaterialFileStore.isSafeFileName(name), isFalse, reason: name);
      }
      expect(MaterialFileStore.isSafeFileName('m_1.m4a'), isTrue);
      await expectLater(
        MaterialFileStore.writeBytes('../escape.txt', [1]),
        throwsFormatException,
      );
      expect(File('${support.path}/escape.txt').existsSync(), isFalse);
      final resolved = await MaterialFileStore.resolve('../patterns.db');
      expect(resolved.existsSync(), isFalse);
    });

    test('an archive entry outside materials/ is rejected unchanged', () async {
      await seedOldInstall();
      final bad = zip(backup(), {
        'materials/../escape.txt': utf8.encode('x'),
      });
      expect(() => DbHelper.previewBundle(bad), throwsFormatException);
      await expectLater(
        DbHelper.instance.importBundle(bad),
        throwsFormatException,
      );
      expect(File('${support.path}/escape.txt').existsSync(), isFalse);
      expect(storedNames(), {'m_old.m4a', 'm_orphan.jpg'});
      expect(await DbHelper.instance.getExposureMaterials(), hasLength(1));
    });

    test('a record pointing outside materials/ is rejected', () {
      final json = jsonEncode(backup(fileNames: ['../patterns.db']));
      expect(() => DbHelper.previewBackup(json), throwsFormatException);
    });
  });

  group('restore replaces media', () {
    test('a media-free bundle leaves no old media to export', () async {
      await seedOldInstall();
      await DbHelper.instance.importBundle(zip(backup(), {}));
      expect(storedNames(), isEmpty);

      final exported = ZipDecoder().decodeBytes(
        await DbHelper.instance.exportBundle(),
      );
      expect(
        exported.files.where((f) => f.name.startsWith('materials/')),
        isEmpty,
      );
    });

    test('a JSON-only restore removes the old media', () async {
      await seedOldInstall();
      await DbHelper.instance.restoreJsonBackup(jsonEncode(backup()));
      expect(storedNames(), isEmpty);
    });

    test('only referenced media is restored and exported', () async {
      await DbHelper.instance.importBundle(
        zip(backup(fileNames: ['m_new.m4a']), {
          'materials/m_new.m4a': utf8.encode('NEW'),
          'materials/m_unreferenced.jpg': [9, 9],
        }),
      );
      expect(storedNames(), {'m_new.m4a'});
      await MaterialFileStore.writeBytes('m_orphan.jpg', [1]);

      final exported = ZipDecoder().decodeBytes(
        await DbHelper.instance.exportBundle(),
      );
      expect(
        exported.files
            .where((f) => f.name.startsWith('materials/'))
            .map((f) => f.name),
        ['materials/m_new.m4a'],
      );
    });

    test('a restore that fails validation keeps rows and media', () async {
      await seedOldInstall();
      final invalid = backup(fileNames: ['m_new.m4a']);
      (invalid['exposure_materials'] as List).first['type'] = 999;
      await expectLater(
        DbHelper.instance.importBundle(
          zip(invalid, {'materials/m_new.m4a': utf8.encode('NEW')}),
        ),
        throwsFormatException,
      );
      expect(storedNames(), {'m_old.m4a', 'm_orphan.jpg'});
      expect(await DbHelper.instance.getExposureMaterials(), hasLength(1));
      expect(Directory('${support.path}/materials.restore').existsSync(),
          isFalse);
    });

    test('an interrupted swap after commit is finished on next use', () async {
      await seedOldInstall();
      final staging = await MaterialFileStore.beginStaging();
      await MaterialFileStore.stageBytes(staging, 'm_new.m4a', [1]);
      await File('${staging.path}/.restore-committed').writeAsBytes([]);
      MaterialFileStore.configureForTesting(support.path);

      await MaterialFileStore.dir();
      expect(storedNames(), {'m_new.m4a'});
      expect(staging.existsSync(), isFalse);
    });

    test('an uncommitted staging folder is discarded on next use', () async {
      await seedOldInstall();
      final staging = await MaterialFileStore.beginStaging();
      await MaterialFileStore.stageBytes(staging, 'm_new.m4a', [1]);
      MaterialFileStore.configureForTesting(support.path);

      await MaterialFileStore.dir();
      expect(storedNames(), {'m_old.m4a', 'm_orphan.jpg'});
      expect(staging.existsSync(), isFalse);
    });
  });

  group('limits', () {
    test('an oversized file is refused before decoding', () {
      expect(
        () => BackupLimits.checkFileLength(BackupLimits.maxFileBytes + 1),
        throwsFormatException,
      );
    });

    test('too many entries are refused', () {
      final files = <String, List<int>>{
        for (var i = 0; i <= BackupLimits.maxEntries; i++)
          'materials/m_$i.bin': const [0],
      };
      expect(
        () => DbHelper.previewBundle(zip(backup(), files)),
        throwsFormatException,
      );
    });

    test('too many records are refused', () {
      final data = {
        'schema_version': 10,
        'journal': List.filled(BackupLimits.maxRows + 1, <String, dynamic>{}),
      };
      expect(
        () => DbHelper.previewBackup(jsonEncode(data)),
        throwsFormatException,
      );
    });
  });

  test('recording scratch sweep removes only old recordings', () async {
    final tmp = await Directory('${support.path}/tmp').create();
    final old = File('${tmp.path}/rec_1.m4a')..writeAsBytesSync([1]);
    old.setLastModifiedSync(DateTime.now().subtract(const Duration(hours: 2)));
    final fresh = File('${tmp.path}/rec_2.m4a')..writeAsBytesSync([1]);
    final other = File('${tmp.path}/other.m4a')..writeAsBytesSync([1]);

    expect(
      await MaterialFileStore.sweepRecordingScratch(temporaryDirectory: tmp),
      1,
    );
    expect(old.existsSync(), isFalse);
    expect(fresh.existsSync(), isTrue);
    expect(other.existsSync(), isTrue);

    await MaterialFileStore.sweepRecordingScratch(
      olderThan: Duration.zero,
      temporaryDirectory: tmp,
    );
    expect(fresh.existsSync(), isFalse);
    expect(other.existsSync(), isTrue);
  });
}
