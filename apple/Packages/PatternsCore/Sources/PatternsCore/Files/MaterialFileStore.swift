import Foundation

/// Exposure-material binaries (loop-tape audio, images), stored exactly as
/// the Flutter app stores them (`lib/services/material_file_store.dart`):
/// files in `<Application Support>/materials/`, with only the relative file
/// name in the database. Names are resolved at use time because the app
/// container path changes between installs.
public struct MaterialFileStore: Sendable {
    public static let folderName = "materials"

    public let directory: URL

    public init(supportDirectory: URL) {
        directory = supportDirectory.appendingPathComponent(Self.folderName, isDirectory: true)
    }

    public struct InvalidFileName: Error, Equatable {
        public let name: String
    }

    /// A stored name must be a plain file name. Backups come from outside
    /// the app, so anything with a path separator or `..` is rejected rather
    /// than written outside the materials folder.
    public static func isSafeFileName(_ name: String) -> Bool {
        !name.isEmpty
            && name != "." && name != ".."
            && !name.contains("/") && !name.contains("\\")
            && !name.contains("\0")
    }

    @discardableResult
    func ensureDirectory(_ fileManager: FileManager = .default) throws -> URL {
        try fileManager.createDirectory(at: directory, withIntermediateDirectories: true)
        return directory
    }

    /// Same naming as Flutter: `m_<microseconds since epoch>.<ext>`.
    public static func generatedName(extension ext: String, now: Date = Date()) -> String {
        let micros = Int64((now.timeIntervalSince1970 * 1_000_000).rounded())
        let cleanExt = ext.hasPrefix(".") ? String(ext.dropFirst()) : ext
        return "m_\(micros).\(cleanExt)"
    }

    /// Copies `source` into the store and returns the relative name to save
    /// in the database.
    public func save(copying source: URL, extension ext: String, fileManager: FileManager = .default) throws -> String {
        try ensureDirectory(fileManager)
        let base = Date()
        var offset = 0.0
        var name = Self.generatedName(extension: ext, now: base)
        while fileManager.fileExists(atPath: directory.appendingPathComponent(name).path) {
            offset += 0.000001
            name = Self.generatedName(extension: ext, now: base.addingTimeInterval(offset))
        }
        try fileManager.copyItem(at: source, to: directory.appendingPathComponent(name))
        return name
    }

    /// Writes raw bytes under a stored name (used when restoring a backup).
    public func write(_ data: Data, named name: String, fileManager: FileManager = .default) throws {
        guard Self.isSafeFileName(name) else { throw InvalidFileName(name: name) }
        try ensureDirectory(fileManager)
        try data.write(to: directory.appendingPathComponent(name), options: .atomic)
    }

    /// The file for a stored name. It may not exist (for example after a
    /// metadata-only restore), so callers check before use.
    public func resolve(_ name: String) -> URL? {
        guard Self.isSafeFileName(name) else { return nil }
        return directory.appendingPathComponent(name)
    }

    public func delete(_ name: String, fileManager: FileManager = .default) throws {
        guard let url = resolve(name), fileManager.fileExists(atPath: url.path) else { return }
        try fileManager.removeItem(at: url)
    }

    /// Every stored file, sorted by name. Backups use only referenced
    /// files; see ``BackupCodec/exportBundle(_:materials:)``.
    public func allFiles(fileManager: FileManager = .default) -> [URL] {
        let items = (try? fileManager.contentsOfDirectory(
            at: directory, includingPropertiesForKeys: [.isRegularFileKey]
        )) ?? []
        return items
            .filter { (try? $0.resourceValues(forKeys: [.isRegularFileKey]).isRegularFile) ?? false }
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }

    // MARK: Restore staging
    //
    // A restore replaces all media: files are written to a staging folder,
    // the database rows commit, and only then does the staging folder take
    // the live folder's place. Same layout as Flutter's MaterialFileStore.

    static let stagingFolderName = "materials.restore"
    static let previousFolderName = "materials.old"
    static let committedMarker = ".restore-committed"

    var stagingDirectory: URL {
        directory.deletingLastPathComponent().appendingPathComponent(Self.stagingFolderName, isDirectory: true)
    }

    var previousDirectory: URL {
        directory.deletingLastPathComponent().appendingPathComponent(Self.previousFolderName, isDirectory: true)
    }

    /// A fresh, empty staging folder for a restore.
    public func beginStaging(fileManager: FileManager = .default) throws -> URL {
        recoverInterruptedRestore(fileManager: fileManager)
        let staging = stagingDirectory
        try? fileManager.removeItem(at: staging)
        try fileManager.createDirectory(at: staging, withIntermediateDirectories: true)
        return staging
    }

    public func stage(_ data: Data, named name: String, in staging: URL) throws {
        guard Self.isSafeFileName(name) else { throw InvalidFileName(name: name) }
        try data.write(to: staging.appendingPathComponent(name), options: .atomic)
    }

    /// Drops a staging folder after a failed restore. The live media is intact.
    public func discardStaging(_ staging: URL, fileManager: FileManager = .default) {
        try? fileManager.removeItem(at: staging)
    }

    /// Replaces the live media with the staged files. Call only after the
    /// database rows of the restore have committed.
    public func commitStaging(_ staging: URL, fileManager: FileManager = .default) throws {
        try Data().write(to: staging.appendingPathComponent(Self.committedMarker))
        try swapIn(fileManager)
    }

    private func swapIn(_ fileManager: FileManager) throws {
        let previous = previousDirectory
        try? fileManager.removeItem(at: previous)
        if fileManager.fileExists(atPath: directory.path) {
            try fileManager.moveItem(at: directory, to: previous)
        }
        try fileManager.moveItem(at: stagingDirectory, to: directory)
        try? fileManager.removeItem(at: directory.appendingPathComponent(Self.committedMarker))
        try? fileManager.removeItem(at: previous)
    }

    /// Finishes or rolls back a restore interrupted by a crash or kill.
    /// Call at launch, before the store is used.
    public func recoverInterruptedRestore(fileManager: FileManager = .default) {
        let staging = stagingDirectory, previous = previousDirectory
        if fileManager.fileExists(atPath: staging.path) {
            if fileManager.fileExists(atPath: staging.appendingPathComponent(Self.committedMarker).path) {
                try? swapIn(fileManager)
                return
            }
            try? fileManager.removeItem(at: staging)
        }
        if fileManager.fileExists(atPath: previous.path) {
            if fileManager.fileExists(atPath: directory.path) {
                try? fileManager.removeItem(at: previous)
            } else {
                try? fileManager.moveItem(at: previous, to: directory)
            }
        }
    }

    /// Removes every stored file ("Wipe all data").
    public func deleteAll(fileManager: FileManager = .default) throws {
        if fileManager.fileExists(atPath: directory.path) {
            try fileManager.removeItem(at: directory)
        }
    }
}
