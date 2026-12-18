import Foundation
import SwiftUI
import UIKit

enum Tab: String, CaseIterable, Identifiable {
    case cockpit, files, find, clean, settings
    var id: String { rawValue }
    var titleKey: String {
        switch self {
        case .cockpit: return "nav_cockpit"
        case .files: return "nav_files"
        case .find: return "nav_find"
        case .clean: return "nav_clean"
        case .settings: return "nav_settings"
        }
    }
    var symbol: String {
        switch self {
        case .cockpit: return "gauge.with.dots.needle.67percent"
        case .files: return "folder.fill"
        case .find: return "magnifyingglass"
        case .clean: return "paintbrush"
        case .settings: return "gearshape"
        }
    }
}

enum ClipboardMode { case copy, move }

@Observable
@MainActor
final class AppModel {
    let store = FileStore()
    var tab: Tab = .cockpit
    var themeMode: ThemeMode {
        didSet { UserDefaults.standard.set(themeMode.rawValue, forKey: "llanio.theme") }
    }
    var gridView: Bool {
        didSet { UserDefaults.standard.set(gridView, forKey: "llanio.grid") }
    }
    var showHidden: Bool {
        didSet { UserDefaults.standard.set(showHidden, forKey: "llanio.hidden") }
    }
    var retentionDays: Int {
        didSet {
            UserDefaults.standard.set(retentionDays, forKey: "llanio.retention")
            store.purgeExpiredTrash(retentionDays: retentionDays)
        }
    }
    var favorites: [String] {
        didSet { UserDefaults.standard.set(favorites, forKey: "llanio.favorites") }
    }
    var externalRoots: [ExternalRoot] = []
    var filesPath: [URL] = []
    var sort = SortOrder()
    var selection: Set<String> = []
    var clipboard: (mode: ClipboardMode, items: [FileItem])?
    var banner: String?
    var cleanResults: [CleanGroup: [CleanCandidate]] = [:]
    var analyzed = false
    var analyzing = false
    var folderScan: [(FileItem, Int64)] = []

    init() {
        let defaults = UserDefaults.standard
        themeMode = ThemeMode(rawValue: defaults.string(forKey: "llanio.theme") ?? "") ?? .system
        gridView = defaults.bool(forKey: "llanio.grid")
        showHidden = defaults.bool(forKey: "llanio.hidden")
        let storedRetention = defaults.integer(forKey: "llanio.retention")
        retentionDays = storedRetention == 0 ? 30 : storedRetention
        favorites = defaults.stringArray(forKey: "llanio.favorites") ?? []
        if let data = defaults.data(forKey: "llanio.externals"),
           let decoded = try? JSONDecoder().decode([ExternalRoot].self, from: data) {
            externalRoots = decoded
        }
        applyTheme()
    }

    var documents: URL { store.documents }

    var accessibleRoots: [URL] {
        [documents] + externalRoots.compactMap { resolve($0) }
    }

    var currentDirectory: URL? { filesPath.last }

    var colorScheme: ColorScheme? {
        switch themeMode {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }

    func applyTheme() {
        let style: UIUserInterfaceStyle
        switch themeMode {
        case .system: style = .unspecified
        case .light: style = .light
        case .dark: style = .dark
        }
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .forEach { $0.overrideUserInterfaceStyle = style }
    }

    func openInternal() {
        filesPath = [documents]
        selection = []
        tab = .files
    }

    func open(_ url: URL) {
        filesPath = pathStack(to: url)
        selection = []
        tab = .files
    }

    func enter(_ url: URL) {
        filesPath.append(url)
        selection = []
    }

    func popFolder() {
        if !selection.isEmpty {
            selection = []
            return
        }
        if !filesPath.isEmpty { filesPath.removeLast() }
    }

    func items(in directory: URL) -> [FileItem] {
        store.list(directory, sort: sort, showHidden: showHidden) ?? []
    }

    func toggleFavorite(_ url: URL) {
        if let idx = favorites.firstIndex(of: url.path) {
            favorites.remove(at: idx)
        } else {
            favorites.append(url.path)
        }
    }

    func isFavorite(_ url: URL) -> Bool { favorites.contains(url.path) }

    func rememberExternal(url: URL) {
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        guard let data = try? url.bookmarkData(options: [], includingResourceValuesForKeys: nil, relativeTo: nil) else { return }
        let root = ExternalRoot(id: UUID().uuidString, name: url.lastPathComponent, bookmark: data)
        externalRoots.append(root)
        persistExternals()
        open(url)
    }

    func resolve(_ root: ExternalRoot) -> URL? {
        var stale = false
        guard let url = try? URL(resolvingBookmarkData: root.bookmark, options: [], relativeTo: nil, bookmarkDataIsStale: &stale) else { return nil }
        _ = url.startAccessingSecurityScopedResource()
        return url
    }

    func persistExternals() {
        if let data = try? JSONEncoder().encode(externalRoots) {
            UserDefaults.standard.set(data, forKey: "llanio.externals")
        }
    }

    func search(query: String) -> [FileItem] {
        let files = store.walkFiles(roots: accessibleRoots, showHidden: showHidden)
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        let filtered: [FileItem]
        if trimmed.isEmpty {
            filtered = files.sorted { $0.modified > $1.modified }
            return Array(filtered.prefix(30))
        }
        let needle = trimmed.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: .current)
        return files.filter {
            $0.name.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: .current).contains(needle)
        }.sorted { $0.name.localizedStandardCompare($1.name) == .orderedAscending }
    }

    func runClean() {
        analyzing = true
        cleanResults = store.analyze(roots: accessibleRoots)
        analyzed = true
        analyzing = false
    }

    func scanFolders() {
        folderScan = store.folderSizes(root: documents)
    }

    func showBanner(_ text: String) {
        banner = text
        Task {
            try? await Task.sleep(nanoseconds: 2_000_000_000)
            if banner == text { banner = nil }
        }
    }

    private func pathStack(to url: URL) -> [URL] {
        var stack: [URL] = []
        var current = url
        let roots = accessibleRoots.map(\.standardizedFileURL.path)
        while true {
            stack.insert(current, at: 0)
            if roots.contains(current.standardizedFileURL.path) { break }
            let parent = current.deletingLastPathComponent()
            if parent.path == current.path { break }
            current = parent
        }
        return stack
    }
}
