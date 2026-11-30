import 'dart:io';

import 'package:flutter/foundation.dart' show visibleForTesting;
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

/// Local filesystem store for Pro "Exposure Material" binaries (loop-tape audio
/// and images). Files live in `<appSupportDir>/materials/`. The database stores
/// only the **relative filename**; callers resolve it to an absolute [File] at
/// use time via [resolve], because the iOS app-container path is not stable
/// across installs/launches.
///
/// Every read, write and delete is confined to the materials folder: names
/// come from backups, which come from outside the app, so anything that is
/// not a plain file name is refused (see [isSafeFileName]). This mirrors
/// `MaterialFileStore.isSafeFileName` in the native app.
class MaterialFileStore {
  static const _folder = 'materials';
  static const _stagingFolder = 'materials.restore';
  static const _previousFolder = 'materials.old';

  /// Present inside the staging folder once the database rows of a restore
  /// have committed, so an interrupted swap can be finished on next use.
  static const _committedMarker = '.restore-committed';

  /// Prefix and extension of loop-tape recordings captured in the temporary
  /// folder before they are copied into the store.
  static const recordingPrefix = 'rec_';
  static const recordingExtension = '.m4a';

  static String? _testingSupportPath;
  static Future<void>? _recovery;

  /// Points the store at [path] instead of the app support directory.
  @visibleForTesting
  static void configureForTesting(String? path) {
    _testingSupportPath = path;
    _recovery = null;
  }

  /// A stored name must be a single plain file name: no directory parts,
  /// no `.`/`..`, no separators of either platform and no NUL.
  static bool isSafeFileName(String name) {
    return name.isNotEmpty &&
        name != '.' &&
        name != '..' &&
        !name.contains('/') &&
        !name.contains('\\') &&
        !name.contains('\u0000') &&
        p.basename(name) == name;
  }

  static Future<String> _supportPath() async =>
      _testingSupportPath ?? (await getApplicationSupportDirectory()).path;

  static Future<Directory> dir() async {
    final support = await _supportPath();
    await (_recovery ??= _recoverInterruptedRestore(support));
    final materials = Directory(p.join(support, _folder));
    if (!await materials.exists()) {
      await materials.create(recursive: true);
    }
    return materials;
  }

  /// Copies [sourcePath] into the materials dir under a generated, collision-free
  /// name keeping the given [extension] (no leading dot). Returns the relative
  /// filename to persist in the database.
  static Future<String> save(String sourcePath, String extension) async {
    final materials = await dir();
    final name =
        'm_${DateTime.now().microsecondsSinceEpoch}.${extension.replaceFirst('.', '')}';
    final dest = p.join(materials.path, name);
    await File(sourcePath).copy(dest);
    return name;
  }

  /// Writes raw [bytes] into the materials dir.
  static Future<void> writeBytes(String fileName, List<int> bytes) async {
    if (!isSafeFileName(fileName)) {
      throw FormatException('Invalid material file name');
    }
    final materials = await dir();
    await File(p.join(materials.path, fileName)).writeAsBytes(bytes);
  }

  /// Absolute [File] for a stored [fileName]. May not exist (e.g. media missing
  /// after a metadata-only restore) - callers should check `existsSync()`.
  /// An unsafe name resolves to a file that never exists.
  static Future<File> resolve(String fileName) async {
    final materials = await dir();
    if (!isSafeFileName(fileName)) {
      return File(p.join(materials.path, '.invalid'));
    }
    return File(p.join(materials.path, fileName));
  }

  static Future<void> delete(String fileName) async {
    if (!isSafeFileName(fileName)) return;
    final materials = await dir();
    final file = File(p.join(materials.path, fileName));
    if (await file.exists()) await file.delete();
  }

  /// Existing stored files for the given names, skipping unsafe or missing
  /// ones. Backups bundle only the files the database still references.
  static Future<List<File>> filesNamed(Iterable<String> names) async {
    final materials = await dir();
    final files = <File>[];
    for (final name in names.toSet()) {
      if (!isSafeFileName(name)) continue;
      final file = File(p.join(materials.path, name));
      if (await file.exists()) files.add(file);
    }
    return files;
  }

  /// Removes every stored file. Called from "Wipe all data".
  static Future<void> deleteAll() async {
    final materials = await dir();
    if (await materials.exists()) {
      await materials.delete(recursive: true);
    }
  }

  // Restore staging. A restore replaces all media: files are written to a
  // staging folder first, the database rows commit, and only then does the
  // staging folder replace the live one. Nothing from before the restore is
  // left behind to be swept into a later export.

  /// A fresh, empty staging folder for a restore.
  static Future<Directory> beginStaging() async {
    await dir();
    final staging = Directory(p.join(await _supportPath(), _stagingFolder));
    if (await staging.exists()) await staging.delete(recursive: true);
    await staging.create(recursive: true);
    return staging;
  }

  /// Writes one restored file into [staging].
  static Future<void> stageBytes(
    Directory staging,
    String fileName,
    List<int> bytes,
  ) async {
    if (!isSafeFileName(fileName)) {
      throw FormatException('Invalid material file name');
    }
    await File(p.join(staging.path, fileName)).writeAsBytes(bytes, flush: true);
  }

  /// Drops a staging folder after a failed restore. The live media is intact.
  static Future<void> discardStaging(Directory staging) async {
    if (await staging.exists()) await staging.delete(recursive: true);
  }

  /// Replaces the live media with [staging]. Call only after the database
  /// rows of the restore have committed.
  static Future<void> commitStaging(Directory staging) async {
    await File(p.join(staging.path, _committedMarker)).writeAsBytes(const []);
    await _swapIn(await _supportPath());
  }

  static Future<void> _swapIn(String support) async {
    final live = Directory(p.join(support, _folder));
    final staging = Directory(p.join(support, _stagingFolder));
    final previous = Directory(p.join(support, _previousFolder));
    if (await previous.exists()) await previous.delete(recursive: true);
    if (await live.exists()) await live.rename(previous.path);
    await staging.rename(live.path);
    final marker = File(p.join(live.path, _committedMarker));
    if (await marker.exists()) await marker.delete();
    if (await previous.exists()) await previous.delete(recursive: true);
  }

  /// Finishes or rolls back a restore that was interrupted (crash, kill).
  static Future<void> _recoverInterruptedRestore(String support) async {
    try {
      final live = Directory(p.join(support, _folder));
      final staging = Directory(p.join(support, _stagingFolder));
      final previous = Directory(p.join(support, _previousFolder));
      if (await staging.exists()) {
        final committed = await File(
          p.join(staging.path, _committedMarker),
        ).exists();
        if (committed) {
          await _swapIn(support);
          return;
        }
        await staging.delete(recursive: true);
      }
      if (await previous.exists()) {
        if (await live.exists()) {
          await previous.delete(recursive: true);
        } else {
          await previous.rename(live.path);
        }
      }
    } catch (_) {
      // Recovery is best effort; the next restore starts from a clean slate.
    }
  }

  /// Deletes loop-tape recordings left in [temporaryDirectory] by a session
  /// that never saved or cancelled. Recordings newer than [olderThan] are
  /// kept so an open recorder is not disturbed; pass [Duration.zero] to
  /// remove all of them (used by "Wipe all data").
  static Future<int> sweepRecordingScratch({
    Duration olderThan = const Duration(hours: 1),
    Directory? temporaryDirectory,
  }) async {
    var removed = 0;
    try {
      final tmp = temporaryDirectory ?? await getTemporaryDirectory();
      if (!await tmp.exists()) return 0;
      final now = DateTime.now();
      await for (final entity in tmp.list(followLinks: false)) {
        if (entity is! File) continue;
        final name = p.basename(entity.path);
        if (!name.startsWith(recordingPrefix) ||
            !name.endsWith(recordingExtension)) {
          continue;
        }
        final modified = await entity.lastModified();
        if (now.difference(modified) < olderThan) continue;
        try {
          await entity.delete();
          removed++;
        } catch (_) {}
      }
    } catch (_) {}
    return removed;
  }
}
