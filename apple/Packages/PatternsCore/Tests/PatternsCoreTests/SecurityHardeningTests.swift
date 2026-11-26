import Foundation
import Testing
import ZIPFoundation
@testable import PatternsCore

/// Behaviour required by the 2026-11-25 security and privacy audit.
@Suite("Security hardening")
struct SecurityHardeningTests {
    // MARK: Helpers

    private func zip(_ entries: [(String, Data)]) throws -> Data {
        let archive = try Archive(accessMode: .create)
        for (path, data) in entries {
            try archive.addEntry(
                with: path, type: .file, uncompressedSize: Int64(data.count),
                provider: { position, size in data.subdata(in: Data.Index(position)..<Data.Index(position) + size) }
            )
        }
        return archive.data!
    }

    private func backupJSON(fileNames: [String]) -> String {
        let rows = fileNames.map { name in
            #"{"type":1,"title":"Tape","text":null,"url":null,"file_name":"\#(name)","linked_hierarchy_id":null,"linked_step_id":null,"created_at":"2026-11-01T10:00:00.000"}"#
        }
        return #"{"schema_version":10,"exposure_materials":[\#(rows.joined(separator: ","))]}"#
    }

    private func storedNames(_ store: MaterialFileStore) -> [String] {
        store.allFiles().map(\.lastPathComponent)
    }

    /// An install with one referenced file and one stray leftover.
    private func seeded() throws -> (TempDir, PatternsDatabase, MaterialFileStore) {
        let dir = try TempDir()
        let database = try PatternsDatabase.inMemory()
        let store = MaterialFileStore(supportDirectory: dir.url)
        try BackupCodec.importBundle(
            try zip([("data.json", Data(backupJSON(fileNames: ["m_old.m4a"]).utf8)),
                     ("materials/m_old.m4a", Data("OLD-PRIVATE".utf8))]),
            into: database, materials: store
        )
        try store.write(Data([1]), named: "m_orphan.jpg")
        #expect(storedNames(store) == ["m_old.m4a", "m_orphan.jpg"])
        return (dir, database, store)
    }

    // MARK: Containment

    @Test("an archive entry outside materials/ rejects the whole backup")
    func rejectsTraversalEntry() throws {
        let (dir, database, store) = try seeded()
        let bad = try zip([("data.json", Data(backupJSON(fileNames: []).utf8)),
                           ("materials/../escape.txt", Data("x".utf8))])
        #expect(throws: BackupFormatError.self) { try BackupCodec.previewBundle(bad) }
        #expect(throws: BackupFormatError.self) { try BackupCodec.importBundle(bad, into: database, materials: store) }
        #expect(!FileManager.default.fileExists(atPath: dir.url.appendingPathComponent("escape.txt").path))
        #expect(storedNames(store) == ["m_old.m4a", "m_orphan.jpg"])
    }

    @Test("a record pointing outside materials/ is rejected")
    func rejectsTraversalRecord() {
        #expect(throws: BackupFormatError.self) {
            try BackupCodec.preview(json: backupJSON(fileNames: ["../patterns.db"]))
        }
    }

    // MARK: Restore replaces media

    @Test("a media-free restore leaves no old media to export")
    func mediaFreeRestore() throws {
        let (dir, database, store) = try seeded()
        defer { withExtendedLifetime(dir) {} }
        try BackupCodec.importBundle(try zip([("data.json", Data(backupJSON(fileNames: []).utf8))]),
                                     into: database, materials: store)
        #expect(storedNames(store).isEmpty)

        let exported = try Archive(data: try BackupCodec.exportBundle(database, materials: store), accessMode: .read)
        #expect(exported.filter { $0.path.hasPrefix("materials/") }.isEmpty)
    }

    @Test("a JSON-only restore removes the old media")
    func jsonRestore() throws {
        let (dir, database, store) = try seeded()
        defer { withExtendedLifetime(dir) {} }
        try BackupCodec.restoreJSON(backupJSON(fileNames: []), into: database, materials: store)
        #expect(storedNames(store).isEmpty)
    }

    @Test("only referenced media is restored and exported")
    func referencedOnly() throws {
        let dir = try TempDir()
        let database = try PatternsDatabase.inMemory()
        let store = MaterialFileStore(supportDirectory: dir.url)
        try BackupCodec.importBundle(
            try zip([("data.json", Data(backupJSON(fileNames: ["m_new.m4a"]).utf8)),
                     ("materials/m_new.m4a", Data("NEW".utf8)),
                     ("materials/m_unreferenced.jpg", Data([9]))]),
            into: database, materials: store
        )
        #expect(storedNames(store) == ["m_new.m4a"])
        try store.write(Data([1]), named: "m_orphan.jpg")

        let exported = try Archive(data: try BackupCodec.exportBundle(database, materials: store), accessMode: .read)
        #expect(exported.filter { $0.path.hasPrefix("materials/") }.map(\.path) == ["materials/m_new.m4a"])
    }

    @Test("a restore whose rows fail to insert keeps the old rows and media")
    func failedInsertKeepsMedia() throws {
        let (dir, database, store) = try seeded()
        let before = try BackupCodec.exportJSON(database)
        // Passes validation but fails on insert (duplicate primary key).
        let row = #"{"id":7,"type":1,"title":"T","file_name":"m_new.m4a","created_at":"2026-11-01T10:00:00.000"}"#
        let json = #"{"schema_version":10,"exposure_materials":[\#(row),\#(row)]}"#
        #expect(throws: (any Error).self) {
            try BackupCodec.importBundle(try zip([("data.json", Data(json.utf8)), ("materials/m_new.m4a", Data([1]))]),
                                         into: database, materials: store)
        }
        #expect(try BackupCodec.exportJSON(database) == before)
        #expect(storedNames(store) == ["m_old.m4a", "m_orphan.jpg"])
        #expect(!FileManager.default.fileExists(atPath: dir.url.appendingPathComponent("materials.restore").path))
    }

    @Test("an interrupted swap is finished only after the rows committed")
    func interruptedSwapRecovery() throws {
        let (dir, _, store) = try seeded()
        defer { withExtendedLifetime(dir) {} }
        var staging = try store.beginStaging()
        try store.stage(Data([1]), named: "m_new.m4a", in: staging)
        store.recoverInterruptedRestore()
        #expect(storedNames(store) == ["m_old.m4a", "m_orphan.jpg"])

        staging = try store.beginStaging()
        try store.stage(Data([1]), named: "m_new.m4a", in: staging)
        try Data().write(to: staging.appendingPathComponent(MaterialFileStore.committedMarker))
        store.recoverInterruptedRestore()
        #expect(storedNames(store) == ["m_new.m4a"])
    }

    // MARK: Limits

    @Test("oversized, crowded and row-heavy backups are refused")
    func limits() throws {
        #expect(throws: BackupFormatError.self) { try BackupLimits.checkFileLength(BackupLimits.maxFileBytes + 1) }

        var entries: [(String, Data)] = [("data.json", Data(backupJSON(fileNames: []).utf8))]
        for i in 0..<BackupLimits.maxEntries { entries.append(("materials/m_\(i).bin", Data([0]))) }
        #expect(throws: BackupFormatError.self) { try BackupCodec.previewBundle(try zip(entries)) }

        let rows = Array(repeating: "{}", count: BackupLimits.maxRows + 1).joined(separator: ",")
        #expect(throws: BackupFormatError.self) { try BackupCodec.preview(json: #"{"journal":[\#(rows)]}"#) }
    }

    // MARK: Snapshot and scratch

    @Test("no snapshot is taken once the native app has launched here")
    func noSnapshotAfterBootstrap() throws {
        let dir = try TempDir()
        try LegacyDataSnapshot.markBootstrapped(supportDirectory: dir.url)
        try Data("db".utf8).write(to: dir.url.appendingPathComponent(PatternsSchema.databaseFileName))
        #expect(try LegacyDataSnapshot.takeIfNeeded(supportDirectory: dir.url) == .nothingToSnapshot)
        #expect(!FileManager.default.fileExists(atPath: dir.url.appendingPathComponent(LegacyDataSnapshot.folderName).path))
    }

    @Test("only a restore onto a new device is treated as one, not a Flutter update")
    func restoreDetection() throws {
        // Update over Flutter data: database present, no marker yet.
        let updated = try TempDir()
        try Data("db".utf8).write(to: updated.url.appendingPathComponent(PatternsSchema.databaseFileName))
        #expect(!LegacyDataSnapshot.isRestoredOntoNewDevice(supportDirectory: updated.url))

        // Restored preferences on a new device: nothing in Application Support.
        let restored = try TempDir()
        #expect(LegacyDataSnapshot.isRestoredOntoNewDevice(supportDirectory: restored.url))

        // Any later launch on the same device.
        try LegacyDataSnapshot.markBootstrapped(supportDirectory: restored.url)
        #expect(!LegacyDataSnapshot.isRestoredOntoNewDevice(supportDirectory: restored.url))
    }

    @Test("a snapshot expires after the retention period and can be removed")
    func snapshotExpiryAndRemoval() throws {
        let dir = try TempDir()
        try Data("db".utf8).write(to: dir.url.appendingPathComponent(PatternsSchema.databaseFileName))
        let taken = Date(timeIntervalSince1970: 1_800_000_000)
        _ = try LegacyDataSnapshot.takeIfNeeded(supportDirectory: dir.url, now: taken)
        let folder = dir.url.appendingPathComponent(LegacyDataSnapshot.folderName)

        #expect(try !LegacyDataSnapshot.purgeIfExpired(supportDirectory: dir.url, now: taken.addingTimeInterval(86_400)))
        #expect(FileManager.default.fileExists(atPath: folder.path))
        #expect(try LegacyDataSnapshot.purgeIfExpired(
            supportDirectory: dir.url, now: taken.addingTimeInterval(LegacyDataSnapshot.retention + 1)))
        #expect(!FileManager.default.fileExists(atPath: folder.path))

        _ = try LegacyDataSnapshot.takeIfNeeded(supportDirectory: dir.url, now: taken)
        try FileManager.default.createDirectory(
            at: dir.url.appendingPathComponent(LegacyDataSnapshot.folderName + ".partial"), withIntermediateDirectories: true)
        try LegacyDataSnapshot.remove(supportDirectory: dir.url)
        #expect(!FileManager.default.fileExists(atPath: folder.path))
        #expect(!FileManager.default.fileExists(atPath: folder.path + ".partial"))
    }

    @Test("the scratch sweep removes only stale recordings")
    func scratchSweep() throws {
        let dir = try TempDir()
        let now = Date()
        func file(_ name: String, age: TimeInterval) throws -> URL {
            let url = dir.url.appendingPathComponent(name)
            try Data([1]).write(to: url)
            try FileManager.default.setAttributes([.modificationDate: now.addingTimeInterval(-age)], ofItemAtPath: url.path)
            return url
        }
        let stale = try file("rec_1.m4a", age: 7200)
        let fresh = try file("rec_2.m4a", age: 10)
        let other = try file("other.m4a", age: 7200)

        #expect(RecordingScratch.sweep(in: dir.url, now: now) == 1)
        #expect(!FileManager.default.fileExists(atPath: stale.path))
        #expect(FileManager.default.fileExists(atPath: fresh.path))
        RecordingScratch.sweep(olderThan: 0, in: dir.url, now: now)
        #expect(!FileManager.default.fileExists(atPath: fresh.path))
        #expect(FileManager.default.fileExists(atPath: other.path))
    }
}
