import Foundation

/// Loop-tape recordings are captured as `rec_<micros>.m4a` in the temporary
/// folder and copied into ``MaterialFileStore`` on save. The recorder deletes
/// its file on save and cancel; this sweep removes anything an interrupted
/// session (crash, force quit) left behind.
public enum RecordingScratch {
    public static let prefix = "rec_"
    public static let fileExtension = "m4a"

    public static func isScratchName(_ name: String) -> Bool {
        name.hasPrefix(prefix) && name.hasSuffix("." + fileExtension)
    }

    /// Deletes scratch recordings last modified more than `age` seconds ago.
    /// Pass `0` to delete every one (used by "Wipe all data"). The default
    /// leaves recordings from a session that is still open.
    @discardableResult
    public static func sweep(
        olderThan age: TimeInterval = 60 * 60,
        in directory: URL = FileManager.default.temporaryDirectory,
        fileManager: FileManager = .default,
        now: Date = Date()
    ) -> Int {
        let items = (try? fileManager.contentsOfDirectory(
            at: directory, includingPropertiesForKeys: [.contentModificationDateKey]
        )) ?? []
        var removed = 0
        for url in items where isScratchName(url.lastPathComponent) {
            let modified = (try? url.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate) ?? .distantPast
            guard now.timeIntervalSince(modified) >= age else { continue }
            if (try? fileManager.removeItem(at: url)) != nil { removed += 1 }
        }
        return removed
    }
}
