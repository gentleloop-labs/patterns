import Foundation

/// When a value from "What would you like more room for?" is shown back,
/// gently: on Today's greeting about one day in three, and before an exercise
/// starts. Never during an exercise, never on a day with a high-distress entry,
/// and never when the reminder is turned off. Days are counted as Android's
/// `LocalDate.toEpochDay()`, so both apps pick the same value on the same day.
public enum ValuesReminder {
    /// Distress at or above this (0 to 10), logged today, keeps values out of sight for the day.
    public static let highDistress = 7

    /// Days since 1970-01-01 for the calendar day `date` falls on in `timeZone`.
    public static func epochDay(_ date: Date, timeZone: TimeZone = .current) -> Int {
        var local = Calendar(identifier: .gregorian)
        local.timeZone = timeZone
        let parts = local.dateComponents([.year, .month, .day], from: date)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(identifier: "UTC")!
        let midnight = utc.date(from: parts)!
        return Int((midnight.timeIntervalSince1970 / 86_400).rounded(.down))
    }

    /// Whether `date` has an OCD entry at high distress: values stay out of sight that day.
    public static func highDistressOn(_ data: ActivitySnapshot, date: Date, timeZone: TimeZone = .current) -> Bool {
        let day = epochDay(date, timeZone: timeZone)
        return data.ocds.contains { entry in
            guard entry.distressLevel >= highDistress, let when = entry.datetime.date(in: timeZone) else { return false }
            return epochDay(when, timeZone: timeZone) == day
        }
    }

    private static func pick(_ values: [String], _ index: Int) -> String? {
        values.isEmpty ? nil : values[((index % values.count) + values.count) % values.count]
    }

    /// The value for Today's greeting line, or nil on most days.
    public static func forToday(_ values: [String], enabled: Bool, epochDay day: Int, highDistressToday: Bool) -> String? {
        if !enabled || highDistressToday { return nil }
        if ((day % 3) + 3) % 3 != 0 { return nil }
        return pick(values, day / 3)
    }

    /// The value for the line before an exercise starts, or nil.
    public static func beforeExercise(_ values: [String], enabled: Bool, epochDay day: Int, highDistressToday: Bool) -> String? {
        (!enabled || highDistressToday) ? nil : pick(values, day)
    }
}
