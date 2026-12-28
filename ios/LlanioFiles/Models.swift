import Foundation
import UniformTypeIdentifiers

enum FileCategory: String, CaseIterable {
    case image, video, audio, document, archive, other, folder

    var labelKey: String {
        switch self {
        case .image: return "cat_image"
        case .video: return "cat_video"
        case .audio: return "cat_audio"
        case .document: return "cat_document"
        case .archive: return "cat_archive"
        case .other, .folder: return "cat_other"
        }
    }

    var symbol: String {
        switch self {
        case .image: return "photo"
        case .video: return "film"
        case .audio: return "music.note"
        case .document: return "doc.text"
        case .archive: return "archivebox"
        case .folder: return "folder.fill"
        case .other: return "doc"
        }
    }
}

enum ViewerKind {
    case image, media, pdf, text, other

    static func of(_ name: String) -> ViewerKind {
        let ext = (name as NSString).pathExtension.lowercased()
        if ext == "pdf" { return .pdf }
        if ["txt", "md", "json", "log", "csv", "xml", "swift", "html"].contains(ext) { return .text }
        switch categoryOf(name) {
        case .image: return .image
        case .video, .audio: return .media
        default: return .other
        }
    }
}

func categoryOf(_ name: String) -> FileCategory {
    let ext = (name as NSString).pathExtension.lowercased()
    if ext.isEmpty { return .other }
    let images: Set<String> = ["jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "svg"]
    let videos: Set<String> = ["mp4", "mkv", "webm", "mov", "avi", "m4v"]
    let audios: Set<String> = ["mp3", "m4a", "aac", "flac", "wav", "ogg"]
    let docs: Set<String> = ["pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "csv", "json", "xml", "html", "htm"]
    let archives: Set<String> = ["zip", "rar", "7z", "tar", "gz"]
    if images.contains(ext) { return .image }
    if videos.contains(ext) { return .video }
    if audios.contains(ext) { return .audio }
    if docs.contains(ext) { return .document }
    if archives.contains(ext) { return .archive }
    return .other
}

struct FileItem: Identifiable, Hashable {
    var id: String { url.path }
    let url: URL
    let name: String
    let isDirectory: Bool
    let size: Int64
    let modified: Date
    let childCount: Int?
    let hidden: Bool
    let category: FileCategory
}

enum SortKey: String, CaseIterable, Identifiable {
    case name, size, date, type
    var id: String { rawValue }
    var labelKey: String {
        switch self {
        case .name: return "sort_name"
        case .size: return "sort_size"
        case .date: return "sort_date"
        case .type: return "sort_type"
        }
    }
}

struct SortOrder: Equatable {
    var key: SortKey = .name
    var ascending: Bool = true
}

enum SizeFormat {
    private static let units = ["B", "KB", "MB", "GB", "TB"]

    static func split(_ bytes: Int64) -> (String, String) {
        if bytes < 1000 { return ("\(max(bytes, 0))", "B") }
        var value = Double(bytes)
        var unit = 0
        while value >= 1000 && unit < units.count - 1 {
            value /= 1000
            unit += 1
        }
        let formatter = NumberFormatter()
        formatter.locale = .current
        formatter.maximumFractionDigits = value >= 100 ? 0 : 1
        formatter.minimumFractionDigits = 0
        return (formatter.string(from: NSNumber(value: value)) ?? "\(value)", units[unit])
    }

    static func format(_ bytes: Int64) -> String {
        let (n, u) = split(bytes)
        return "\(n) \(u)"
    }
}

struct VolumeStats {
    var total: Int64
    var free: Int64
    var used: Int64 { max(total - free, 0) }
    var fraction: Double { total > 0 ? Double(used) / Double(total) : 0 }
}

struct ExternalRoot: Identifiable, Codable, Hashable {
    var id: String
    var name: String
    var bookmark: Data
}

struct TrashEntry: Identifiable, Codable, Hashable {
    var id: String
    var originalPath: String
    var deletedAt: Date
    var size: Int64
    var isDirectory: Bool
    var name: String { URL(fileURLWithPath: originalPath).lastPathComponent }
}

enum CleanGroup: String, CaseIterable, Identifiable {
    case large, duplicates, oldDownloads, emptyFolders, temp
    var id: String { rawValue }
    var titleKey: String {
        switch self {
        case .large: return "group_large"
        case .duplicates: return "group_dups"
        case .oldDownloads: return "group_old_dl"
        case .emptyFolders: return "group_empty"
        case .temp: return "group_temp"
        }
    }
    var bodyKey: String {
        switch self {
        case .large: return "group_large_body"
        case .duplicates: return "group_dups_body"
        case .oldDownloads: return "group_old_dl_body"
        case .emptyFolders: return "group_empty_body"
        case .temp: return "group_temp_body"
        }
    }
}

struct CleanCandidate: Identifiable, Hashable {
    var id: String { item.url.path }
    var item: FileItem
    var kept: Bool
}

enum FileOpError: LocalizedError {
    case exists, invalid, io
    var errorDescription: String? {
        switch self {
        case .exists: return L10n.t("fail_exists")
        case .invalid: return L10n.t("fail_invalid")
        case .io: return L10n.t("fail_io")
        }
    }
}

func isValidFileName(_ name: String) -> Bool {
    let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
    return !trimmed.isEmpty && !trimmed.contains("/") && trimmed != "." && trimmed != ".."
}

func uniqueName(in directory: URL, preferred: String) -> String {
    let fm = FileManager.default
    if !fm.fileExists(atPath: directory.appendingPathComponent(preferred).path) { return preferred }
    let ns = preferred as NSString
    let ext = ns.pathExtension
    let stem = ext.isEmpty ? preferred : ns.deletingPathExtension
    var i = 2
    while true {
        let candidate = ext.isEmpty ? "\(stem) \(i)" : "\(stem) \(i).\(ext)"
        if !fm.fileExists(atPath: directory.appendingPathComponent(candidate).path) { return candidate }
        i += 1
    }
}
