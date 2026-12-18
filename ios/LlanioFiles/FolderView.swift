import SwiftUI
import UIKit

struct FolderView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    let directory: URL

    @State private var query = ""
    @State private var searching = false
    @State private var preview: FileItem?
    @State private var renameItem: FileItem?
    @State private var renameText = ""
    @State private var newFolder = false
    @State private var newFolderName = ""
    @State private var props: FileItem?
    @State private var confirmTrash = false
    @State private var pickingDest = false
    @State private var shareItems: [URL] = []
    @State private var errorText: String?

    var body: some View {
        let items = visibleItems
        VStack(spacing: 0) {
            breadcrumb
            if searching {
                TextField(L10n.t("search_hint", directory.lastPathComponent), text: $query)
                    .textFieldStyle(.roundedBorder)
                    .padding(.horizontal, 20)
                    .padding(.bottom, 8)
            }
            if items.isEmpty {
                Spacer()
                Text(query.isEmpty ? L10n.t("empty_folder") : L10n.t("search_none"))
                    .foregroundStyle(palette.inkSoft)
                Spacer()
            } else if model.gridView {
                grid(items)
            } else {
                list(items)
            }
            if !model.selection.isEmpty {
                selectionBar
            } else if model.clipboard != nil {
                pasteBar
            }
        }
        .background(palette.ground.ignoresSafeArea())
        .navigationTitle(directory.standardizedFileURL == model.documents.standardizedFileURL ? L10n.t("block_internal") : directory.lastPathComponent)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { toolbar }
        .fullScreenCover(item: $preview) { item in
            ViewerHost(item: item, siblings: items.filter { !$0.isDirectory })
        }
        .alert(L10n.t("action_rename"), isPresented: Binding(get: { renameItem != nil }, set: { if !$0 { renameItem = nil } })) {
            TextField(L10n.t("name_label"), text: $renameText)
            Button(L10n.t("action_save")) { applyRename() }
            Button(L10n.t("action_cancel"), role: .cancel) { renameItem = nil }
        }
        .alert(L10n.t("action_new_folder"), isPresented: $newFolder) {
            TextField(L10n.t("name_label"), text: $newFolderName)
            Button(L10n.t("action_create")) { createFolder() }
            Button(L10n.t("action_cancel"), role: .cancel) {}
        }
        .alert(L10n.t("delete_title"), isPresented: $confirmTrash) {
            Button(L10n.t("action_delete"), role: .destructive) { trashSelection() }
            Button(L10n.t("action_cancel"), role: .cancel) {}
        } message: {
            Text(L10n.t("delete_body", model.retentionDays))
        }
        .alert(L10n.t("action_properties"), isPresented: Binding(get: { props != nil }, set: { if !$0 { props = nil } })) {
            Button(L10n.t("action_ok"), role: .cancel) { props = nil }
        } message: {
            if let props {
                Text(propertiesText(props))
            }
        }
        .alert(errorText ?? "", isPresented: Binding(get: { errorText != nil }, set: { if !$0 { errorText = nil } })) {
            Button(L10n.t("action_ok"), role: .cancel) { errorText = nil }
        }
        .sheet(isPresented: $pickingDest) {
            DestinationPicker { dest in
                applyClipboard(to: dest)
            }
        }
        .sheet(isPresented: Binding(get: { !shareItems.isEmpty }, set: { if !$0 { shareItems = [] } })) {
            ShareSheet(urls: shareItems)
        }
    }

    private var visibleItems: [FileItem] {
        let items = model.items(in: directory)
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return items }
        let needle = trimmed.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: .current)
        return items.filter { $0.name.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: .current).contains(needle) }
    }

    private var breadcrumb: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                ForEach(Array(model.filesPath.enumerated()), id: \.offset) { index, url in
                    Button(url == model.documents ? L10n.t("block_internal") : url.lastPathComponent) {
                        model.filesPath = Array(model.filesPath.prefix(index + 1))
                    }
                    .font(.caption.weight(.medium))
                    if index < model.filesPath.count - 1 {
                        Image(systemName: "chevron.right").font(.caption2).foregroundStyle(palette.inkSoft)
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
    }

    private func list(_ items: [FileItem]) -> some View {
        List(items) { item in
            Group {
                if item.isDirectory && model.selection.isEmpty {
                    NavigationLink(value: item.url) {
                        FileRow(item: item, selected: false, selecting: false)
                    }
                } else {
                    Button { tap(item) } label: {
                        FileRow(item: item, selected: model.selection.contains(item.id), selecting: !model.selection.isEmpty)
                    }
                    .buttonStyle(.plain)
                }
            }
            .onLongPressGesture { model.selection.insert(item.id) }
            .listRowBackground(palette.card)
            .accessibilityIdentifier("file.\(item.name)")
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
    }

    private func grid(_ items: [FileItem]) -> some View {
        ScrollView {
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 104), spacing: 12)], spacing: 12) {
                ForEach(items) { item in
                    Group {
                        if item.isDirectory && model.selection.isEmpty {
                            NavigationLink(value: item.url) {
                                gridTile(item)
                            }
                            .buttonStyle(.plain)
                        } else {
                            Button { tap(item) } label: { gridTile(item) }
                                .buttonStyle(.plain)
                        }
                    }
                    .onLongPressGesture { model.selection.insert(item.id) }
                    .accessibilityIdentifier("file.\(item.name)")
                }
            }
            .padding(16)
        }
    }

    @ToolbarContentBuilder
    private var toolbar: some ToolbarContent {
        ToolbarItemGroup(placement: .topBarTrailing) {
            Button { searching.toggle(); if !searching { query = "" } } label: {
                Image(systemName: "magnifyingglass")
            }
            Button { model.gridView.toggle() } label: {
                Image(systemName: model.gridView ? "list.bullet" : "square.grid.2x2")
            }
            Menu {
                ForEach(SortKey.allCases) { key in
                    Button(L10n.t(key.labelKey)) {
                        if model.sort.key == key { model.sort.ascending.toggle() } else { model.sort = SortOrder(key: key, ascending: true) }
                    }
                }
                Divider()
                Button(L10n.t("action_new_folder")) { newFolderName = ""; newFolder = true }
                Button(L10n.t("action_select_all")) {
                    model.selection = Set(visibleItems.map(\.id))
                }
                Toggle(L10n.t("action_show_hidden"), isOn: Binding(get: { model.showHidden }, set: { model.showHidden = $0 }))
            } label: {
                Image(systemName: "ellipsis.circle")
            }
        }
    }

    private var selectionBar: some View {
        let selected = visibleItems.filter { model.selection.contains($0.id) }
        return VStack(spacing: 8) {
            Text(L10n.t("selected_count", selected.count)).font(.caption)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack {
                    actionButton("doc.on.doc", "action_copy") { model.clipboard = (.copy, selected); model.selection = [] }
                    actionButton("folder", "action_move") { model.clipboard = (.move, selected); model.selection = [] }
                    if selected.count == 1 {
                        actionButton("pencil", "action_rename") {
                            renameItem = selected[0]
                            renameText = selected[0].name
                        }
                    }
                    actionButton("square.and.arrow.up", "action_share") { shareItems = selected.map(\.url) }
                    actionButton("archivebox", "action_zip") { compress(selected) }
                    if selected.count == 1 && selected[0].name.lowercased().hasSuffix(".zip") {
                        actionButton("archivebox.fill", "action_extract") { extract(selected[0]) }
                    }
                    actionButton("star", selected.count == 1 && model.isFavorite(selected[0].url) ? "action_unfavorite" : "action_favorite") {
                        if let first = selected.first { model.toggleFavorite(first.url) }
                    }
                    if selected.count == 1 {
                        actionButton("info.circle", "action_properties") { props = selected[0] }
                    }
                    actionButton("trash", "action_delete") { confirmTrash = true }
                }
                .padding(.horizontal, 12)
            }
        }
        .padding(.vertical, 10)
        .background(palette.card)
    }

    private var pasteBar: some View {
        HStack {
            Button(model.clipboard?.mode == .move ? L10n.t("action_move_here") : L10n.t("action_paste_here")) {
                applyClipboard(to: directory)
            }
            .buttonStyle(.borderedProminent)
            .tint(palette.ink)
            Button(L10n.t("action_cancel")) { model.clipboard = nil }
        }
        .padding()
        .background(palette.card)
    }

    private func actionButton(_ icon: String, _ key: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Image(systemName: icon)
                Text(L10n.t(key)).font(.caption2)
            }
            .frame(minWidth: 64)
        }
    }

    private func gridTile(_ item: FileItem) -> some View {
        VStack(spacing: 6) {
            ThumbnailView(item: item)
                .frame(height: 96)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .overlay(alignment: .topTrailing) {
                    if model.selection.contains(item.id) {
                        Image(systemName: "checkmark.circle.fill").padding(6)
                    }
                }
            Text(item.name)
                .font(.caption)
                .lineLimit(2)
                .multilineTextAlignment(.center)
        }
    }

    private func tap(_ item: FileItem) {
        if !model.selection.isEmpty {
            if model.selection.contains(item.id) { model.selection.remove(item.id) } else { model.selection.insert(item.id) }
            return
        }
        if item.isDirectory {
            model.enter(item.url)
        } else {
            preview = item
        }
    }

    private func applyRename() {
        guard let item = renameItem else { return }
        do {
            try model.store.rename(item, to: renameText)
            model.selection = []
        } catch {
            errorText = error.localizedDescription
        }
        renameItem = nil
    }

    private func createFolder() {
        do { try model.store.createFolder(in: directory, name: newFolderName) }
        catch { errorText = error.localizedDescription }
    }

    private func trashSelection() {
        let selected = visibleItems.filter { model.selection.contains($0.id) }
        do {
            _ = try model.store.trash(selected)
            model.selection = []
            model.showBanner(L10n.t("trashed"))
        } catch {
            errorText = error.localizedDescription
        }
    }

    private func compress(_ items: [FileItem]) {
        do {
            _ = try model.store.compress(items, in: directory)
            model.selection = []
        } catch {
            errorText = error.localizedDescription
        }
    }

    private func extract(_ item: FileItem) {
        do {
            try model.store.extract(item)
            model.selection = []
        } catch {
            errorText = error.localizedDescription
        }
    }

    private func applyClipboard(to dest: URL) {
        guard let clipboard = model.clipboard else { return }
        do {
            if clipboard.mode == .copy {
                try model.store.copy(clipboard.items, to: dest)
            } else {
                try model.store.move(clipboard.items, to: dest)
            }
            model.clipboard = nil
        } catch {
            errorText = error.localizedDescription
        }
    }

    private func propertiesText(_ item: FileItem) -> String {
        let size = item.isDirectory ? model.store.directorySize(item.url) : item.size
        let formatter = DateFormatter()
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        var lines = [
            "\(L10n.t("props_location")): \(item.url.path)",
            "\(L10n.t("props_size")): \(SizeFormat.format(size))",
            "\(L10n.t("props_modified")): \(formatter.string(from: item.modified))",
        ]
        if let count = item.childCount {
            lines.append("\(L10n.t("props_contents")): \(L10n.t("items_count", count))")
        }
        return lines.joined(separator: "\n")
    }
}

struct FileRow: View {
    @Environment(\.palette) private var palette
    let item: FileItem
    var selected: Bool
    var selecting: Bool

    var body: some View {
        HStack(spacing: 12) {
            ThumbnailView(item: item)
                .frame(width: 40, height: 40)
                .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
            VStack(alignment: .leading, spacing: 2) {
                Text(item.name).font(.subheadline.weight(.semibold)).lineLimit(1)
                Text(subtitle).font(.caption).foregroundStyle(palette.inkSoft)
            }
            Spacer()
            if selecting {
                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
            }
        }
        .padding(.vertical, 6)
    }

    private var subtitle: String {
        let formatter = DateFormatter()
        formatter.dateStyle = .medium
        if item.isDirectory {
            return L10n.t("items_count", item.childCount ?? 0)
        }
        return "\(SizeFormat.format(item.size)) · \(formatter.string(from: item.modified))"
    }
}

struct ThumbnailView: View {
    @Environment(\.palette) private var palette
    let item: FileItem

    var body: some View {
        ZStack {
            palette.track
            if item.category == .image, let image = UIImage(contentsOfFile: item.url.path) {
                Image(uiImage: image).resizable().scaledToFill()
            } else {
                Image(systemName: item.category.symbol)
                    .foregroundStyle(palette.ink)
            }
        }
    }
}

struct DestinationPicker: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    var onPick: (URL) -> Void
    @State private var path: [URL] = []

    var body: some View {
        NavigationStack(path: $path) {
            List {
                Button(L10n.t("block_internal")) { path = [model.documents] }
                ForEach(model.externalRoots) { root in
                    if let url = model.resolve(root) {
                        Button(root.name) { path = [url] }
                    }
                }
            }
            .navigationTitle(L10n.t("pick_destination"))
            .navigationDestination(for: URL.self) { url in
                destFolder(url)
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_cancel")) { dismiss() }
                }
            }
        }
    }

    private func destFolder(_ url: URL) -> some View {
        let folders = model.items(in: url).filter(\.isDirectory)
        return List {
            Button(model.clipboard?.mode == .move ? L10n.t("action_move_here") : L10n.t("action_paste_here")) {
                onPick(url)
                dismiss()
            }
            ForEach(folders) { folder in
                NavigationLink(folder.name, value: folder.url)
            }
        }
        .navigationTitle(url.lastPathComponent)
    }
}

struct ShareSheet: UIViewControllerRepresentable {
    let urls: [URL]
    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: urls, applicationActivities: nil)
    }
    func updateUIViewController(_ uiViewController: UIActivityViewController, context: Context) {}
}
