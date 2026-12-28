import Foundation
import CryptoKit
import Darwin

final class FileStore {
    let documents: URL
    let trashDirectory: URL
    private let indexURL: URL
    private let fm = FileManager.default

    init(documents: URL = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]) {
        self.documents = documents
        self.trashDirectory = documents.appendingPathComponent(".LlanioTrash", isDirectory: true)
        self.indexURL = trashDirectory.appendingPathComponent("index.json")
        try? fm.createDirectory(at: documents, withIntermediateDirectories: true)
        try? fm.createDirectory(at: trashDirectory, withIntermediateDirectories: true)
        SampleData.seedIfNeeded(into: documents)
        purgeExpiredTrash()
    }

    func deviceVolume() -> VolumeStats {
        let values = try? documents.resourceValues(forKeys: [
            .volumeTotalCapacityKey,
            .volumeAvailableCapacityForImportantUsageKey,
            .volumeAvailableCapacityKey,
        ])
        let total = Int64(values?.volumeTotalCapacity ?? 0)
        let freeImportant = values?.volumeAvailableCapacityForImportantUsage ?? 0
        let free = freeImportant > 0 ? freeImportant : Int64(values?.volumeAvailableCapacity ?? 0)
        return VolumeStats(total: total, free: free)
    }

    func ramUsage() -> (used: Int64, total: Int64) {
        let total = Int64(ProcessInfo.processInfo.physicalMemory)
        var stats = vm_statistics64()
        var count = mach_msg_type_number_t(MemoryLayout<vm_statistics64_data_t>.size / MemoryLayout<integer_t>.size)
        let kr = withUnsafeMutablePointer(to: &stats) {
            $0.withMemoryRebound(to: integer_t.self, capacity: Int(count)) {
                host_statistics64(mach_host_self(), HOST_VM_INFO64, $0, &count)
            }
        }
        guard kr == KERN_SUCCESS else { return (0, total) }
        let page = Int64(vm_kernel_page_size)
        let used = (Int64(stats.active_count) + Int64(stats.wire_count) + Int64(stats.compressor_page_count)) * page
        return (min(used, total), total)
    }

    func list(_ directory: URL, sort: SortOrder, showHidden: Bool) -> [FileItem]? {
        guard fm.fileExists(atPath: directory.path) else { return nil }
        guard let children = try? fm.contentsOfDirectory(
            at: directory,
            includingPropertiesForKeys: [.isDirectoryKey, .fileSizeKey, .contentModificationDateKey, .isHiddenKey],
            options: []
        ) else { return nil }
        let items = children.compactMap { url -> FileItem? in
            if url.lastPathComponent == ".LlanioTrash" { return nil }
            let item = makeItem(url)
            if !showHidden && item.hidden { return nil }
            return item
        }
        return sorted(items, sort: sort)
    }

    func makeItem(_ url: URL) -> FileItem {
        let values = try? url.resourceValues(forKeys: [.isDirectoryKey, .fileSizeKey, .contentModificationDateKey, .isHiddenKey])
        let isDir = values?.isDirectory ?? false
        let name = url.lastPathComponent
        let children = isDir ? (try? fm.contentsOfDirectory(atPath: url.path).filter { $0 != ".LlanioTrash" }.count) : nil
        return FileItem(
            url: url,
            name: name,
            isDirectory: isDir,
            size: isDir ? 0 : Int64(values?.fileSize ?? 0),
            modified: values?.contentModificationDate ?? Date.distantPast,
            childCount: children,
            hidden: (values?.isHidden ?? false) || name.hasPrefix("."),
            category: isDir ? .folder : categoryOf(name)
        )
    }

    func sorted(_ items: [FileItem], sort: SortOrder) -> [FileItem] {
        items.sorted { a, b in
            if a.isDirectory != b.isDirectory { return a.isDirectory && !b.isDirectory }
            let result: ComparisonResult
            switch sort.key {
            case .name:
                result = a.name.localizedStandardCompare(b.name)
            case .size:
                result = a.size == b.size ? a.name.localizedStandardCompare(b.name) : (a.size < b.size ? .orderedAscending : .orderedDescending)
            case .date:
                result = a.modified == b.modified ? a.name.localizedStandardCompare(b.name) : (a.modified < b.modified ? .orderedAscending : .orderedDescending)
            case .type:
                let ae = (a.name as NSString).pathExtension.lowercased()
                let be = (b.name as NSString).pathExtension.lowercased()
                result = ae == be ? a.name.localizedStandardCompare(b.name) : (ae < be ? .orderedAscending : .orderedDescending)
            }
            return sort.ascending ? result == .orderedAscending : result == .orderedDescending
        }
    }

    func walkFiles(roots: [URL], showHidden: Bool) -> [FileItem] {
        var out: [FileItem] = []
        for root in roots {
            guard let enumerator = fm.enumerator(at: root, includingPropertiesForKeys: [.isDirectoryKey, .fileSizeKey, .contentModificationDateKey], options: [.skipsPackageDescendants]) else { continue }
            for case let url as URL in enumerator {
                if url.path.contains("/.LlanioTrash") { continue }
                let item = makeItem(url)
                if item.isDirectory { continue }
                if !showHidden && item.hidden { continue }
                out.append(item)
            }
        }
        return out
    }

    func folderSizes(root: URL) -> [(FileItem, Int64)] {
        guard let children = list(root, sort: SortOrder(), showHidden: true) else { return [] }
        return children.map { item in
            (item, item.isDirectory ? directorySize(item.url) : item.size)
        }.sorted { $0.1 > $1.1 }
    }

    func directorySize(_ url: URL) -> Int64 {
        walkFiles(roots: [url], showHidden: true).reduce(0) { $0 + $1.size }
    }

    func categoryUsage(roots: [URL]) -> [(FileCategory, Int64)] {
        var map: [FileCategory: Int64] = [:]
        for file in walkFiles(roots: roots, showHidden: true) {
            map[file.category, default: 0] += file.size
        }
        return FileCategory.allCases.filter { $0 != .folder }.compactMap { cat in
            guard let size = map[cat], size > 0 else { return nil }
            return (cat, size)
        }.sorted { $0.1 > $1.1 }
    }

    func createFolder(in directory: URL, name: String) throws {
        guard isValidFileName(name) else { throw FileOpError.invalid }
        let dest = directory.appendingPathComponent(name)
        if fm.fileExists(atPath: dest.path) { throw FileOpError.exists }
        try fm.createDirectory(at: dest, withIntermediateDirectories: false)
    }

    func rename(_ item: FileItem, to name: String) throws {
        guard isValidFileName(name) else { throw FileOpError.invalid }
        let dest = item.url.deletingLastPathComponent().appendingPathComponent(name)
        if dest.path == item.url.path { return }
        if fm.fileExists(atPath: dest.path) { throw FileOpError.exists }
        try fm.moveItem(at: item.url, to: dest)
    }

    func copy(_ items: [FileItem], to directory: URL) throws {
        for item in items {
            if item.isDirectory && directory.path.hasPrefix(item.url.path + "/") { throw FileOpError.io }
            let name = uniqueName(in: directory, preferred: item.name)
            try fm.copyItem(at: item.url, to: directory.appendingPathComponent(name))
        }
    }

    func move(_ items: [FileItem], to directory: URL) throws {
        for item in items {
            if item.url.deletingLastPathComponent().path == directory.path { continue }
            if item.isDirectory && directory.path.hasPrefix(item.url.path + "/") { throw FileOpError.io }
            let name = uniqueName(in: directory, preferred: item.name)
            try fm.moveItem(at: item.url, to: directory.appendingPathComponent(name))
        }
    }

    func compress(_ items: [FileItem], in directory: URL) throws -> URL {
        let base = items.count == 1 ? (items[0].name as NSString).deletingPathExtension : "Archive"
        let name = uniqueName(in: directory, preferred: "\(base).zip")
        let dest = directory.appendingPathComponent(name)
        try ZipOps.compress(items: items.map(\.url), to: dest)
        return dest
    }

    func extract(_ item: FileItem) throws {
        try ZipOps.extract(zip: item.url, to: item.url.deletingLastPathComponent())
    }

    func trash(_ items: [FileItem]) throws -> [TrashEntry] {
        var added: [TrashEntry] = []
        var index = readTrash()
        for item in items {
            let id = UUID().uuidString
            let dest = trashDirectory.appendingPathComponent(id)
            try fm.moveItem(at: item.url, to: dest)
            let size = item.isDirectory ? directorySize(dest) : item.size
            let entry = TrashEntry(id: id, originalPath: item.url.path, deletedAt: Date(), size: size, isDirectory: item.isDirectory)
            index.append(entry)
            added.append(entry)
        }
        try writeTrash(index)
        return added
    }

    func listTrash() -> [TrashEntry] {
        readTrash().sorted { $0.deletedAt > $1.deletedAt }
    }

    func restore(_ entry: TrashEntry) throws {
        let payload = trashDirectory.appendingPathComponent(entry.id)
        let original = URL(fileURLWithPath: entry.originalPath)
        try fm.createDirectory(at: original.deletingLastPathComponent(), withIntermediateDirectories: true)
        let dest: URL
        if fm.fileExists(atPath: original.path) {
            dest = original.deletingLastPathComponent().appendingPathComponent(uniqueName(in: original.deletingLastPathComponent(), preferred: original.lastPathComponent))
        } else {
            dest = original
        }
        try fm.moveItem(at: payload, to: dest)
        try writeTrash(readTrash().filter { $0.id != entry.id })
    }

    func emptyTrash() throws {
        for entry in readTrash() {
            try? fm.removeItem(at: trashDirectory.appendingPathComponent(entry.id))
        }
        try writeTrash([])
    }

    func deleteForever(_ items: [FileItem]) throws {
        for item in items {
            try fm.removeItem(at: item.url)
        }
    }

    func purgeExpiredTrash(retentionDays: Int = UserDefaults.standard.integer(forKey: "llanio.retention").nonZero ?? 30) {
        let cutoff = Date().addingTimeInterval(-Double(retentionDays) * 24 * 3600)
        var kept: [TrashEntry] = []
        for entry in readTrash() {
            if entry.deletedAt < cutoff {
                try? fm.removeItem(at: trashDirectory.appendingPathComponent(entry.id))
            } else {
                kept.append(entry)
            }
        }
        try? writeTrash(kept)
    }

    func analyze(roots: [URL]) -> [CleanGroup: [CleanCandidate]] {
        let files = walkFiles(roots: roots, showHidden: true)
        var result: [CleanGroup: [CleanCandidate]] = [:]
        result[.large] = files.filter { $0.size >= 100_000_000 }.map { CleanCandidate(item: $0, kept: false) }
        result[.duplicates] = duplicates(in: files)
        let download = documents.appendingPathComponent("Download")
        let cutoff = Date().addingTimeInterval(-90 * 24 * 3600)
        result[.oldDownloads] = files.filter { $0.url.path.hasPrefix(download.path) && $0.modified < cutoff }.map { CleanCandidate(item: $0, kept: false) }
        result[.emptyFolders] = emptyFolders(roots: roots).map { CleanCandidate(item: $0, kept: false) }
        result[.temp] = files.filter { name in
            let n = name.name.lowercased()
            return n.hasSuffix(".tmp") || n.hasSuffix(".part") || n.hasSuffix(".crdownload")
        }.map { CleanCandidate(item: $0, kept: false) }
        return result
    }

    private func duplicates(in files: [FileItem]) -> [CleanCandidate] {
        let bySize = Dictionary(grouping: files.filter { $0.size > 0 }, by: \.size)
        var out: [CleanCandidate] = []
        for group in bySize.values where group.count > 1 {
            let hashed = group.compactMap { item -> (FileItem, String)? in
                guard let hash = sha256(item.url) else { return nil }
                return (item, hash)
            }
            let byHash = Dictionary(grouping: hashed, by: \.1)
            for copies in byHash.values where copies.count > 1 {
                let ordered = copies.map(\.0).sorted { $0.modified < $1.modified }
                for (i, item) in ordered.enumerated() {
                    out.append(CleanCandidate(item: item, kept: i == 0))
                }
            }
        }
        return out
    }

    private func emptyFolders(roots: [URL]) -> [FileItem] {
        var out: [FileItem] = []
        for root in roots {
            guard let enumerator = fm.enumerator(at: root, includingPropertiesForKeys: [.isDirectoryKey], options: []) else { continue }
            for case let url as URL in enumerator {
                if url.path.contains("/.LlanioTrash") { continue }
                var isDir: ObjCBool = false
                fm.fileExists(atPath: url.path, isDirectory: &isDir)
                guard isDir.boolValue else { continue }
                let children = (try? fm.contentsOfDirectory(atPath: url.path)) ?? []
                if children.isEmpty { out.append(makeItem(url)) }
            }
        }
        return out
    }

    private func sha256(_ url: URL) -> String? {
        guard let handle = try? FileHandle(forReadingFrom: url) else { return nil }
        defer { try? handle.close() }
        var hasher = SHA256()
        while autoreleasepool(invoking: {
            let chunk = handle.readData(ofLength: 64 * 1024)
            if chunk.isEmpty { return false }
            hasher.update(data: chunk)
            return true
        }) {}
        return hasher.finalize().map { String(format: "%02x", $0) }.joined()
    }

    private func readTrash() -> [TrashEntry] {
        guard let data = try? Data(contentsOf: indexURL) else { return [] }
        return (try? JSONDecoder().decode([TrashEntry].self, from: data)) ?? []
    }

    private func writeTrash(_ entries: [TrashEntry]) throws {
        let data = try JSONEncoder().encode(entries)
        try data.write(to: indexURL, options: .atomic)
    }
}

private extension Int {
    var nonZero: Int? { self == 0 ? nil : self }
}
