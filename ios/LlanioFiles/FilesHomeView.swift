import SwiftUI
import UniformTypeIdentifiers

struct FilesHomeView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @State private var picking = false
    @State private var showLive = false

    private let quick: [(String, String, String)] = [
        ("Download", "qa_download", "arrow.down.circle"),
        ("DCIM", "qa_dcim", "camera"),
        ("Pictures", "qa_pictures", "photo"),
        ("Documents", "qa_documents", "doc"),
        ("Music", "qa_music", "music.note"),
        ("Movies", "qa_movies", "film"),
    ]

    var body: some View {
        @Bindable var model = model
        NavigationStack(path: $model.filesPath) {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(L10n.t("home_storage"))
                        .font(.largeTitle.weight(.semibold))
                    HStack(alignment: .top, spacing: 12) {
                        volumeCard(
                            title: L10n.t("block_internal"),
                            subtitle: L10n.t("block_internal_sub"),
                            icon: "iphone",
                            stats: model.store.deviceVolume(),
                            enabled: true
                        ) {
                            model.filesPath = [model.documents]
                        }
                        .accessibilityIdentifier("files.internal")
                        volumeCard(
                            title: L10n.t("block_external"),
                            subtitle: model.externalRoots.first?.name ?? L10n.t("block_external_none"),
                            icon: "externaldrive",
                            stats: nil,
                            enabled: true
                        ) {
                            if let root = model.externalRoots.first, let url = model.resolve(root) {
                                model.filesPath = [url]
                            } else {
                                picking = true
                            }
                        }
                        .accessibilityIdentifier("files.external")
                    }

                    Button { showLive = true } label: {
                        SectionCard {
                            HStack(spacing: 14) {
                                Image(systemName: "circle.hexagongrid.fill")
                                    .foregroundStyle(palette.accent)
                                VStack(alignment: .leading) {
                                    Text(L10n.t("live_title")).font(.headline)
                                    Text(L10n.t("live_subtitle"))
                                        .font(.caption)
                                        .foregroundStyle(palette.inkSoft)
                                }
                                Spacer()
                                Image(systemName: "chevron.right").foregroundStyle(palette.inkSoft)
                            }
                        }
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("files.live")

                    Text(L10n.t("home_quick"))
                        .font(.headline)
                        .padding(.top, 8)
                    LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                        ForEach(quick, id: \.0) { folder, key, icon in
                            Button {
                                model.filesPath = [model.documents, model.documents.appendingPathComponent(folder)]
                            } label: {
                                SectionCard(padding: 16) {
                                    Image(systemName: icon)
                                    Text(L10n.t(key))
                                        .font(.subheadline.weight(.medium))
                                        .padding(.top, 8)
                                }
                            }
                            .buttonStyle(.plain)
                            .accessibilityIdentifier("quick.\(folder)")
                        }
                    }

                    if !model.favorites.isEmpty {
                        Text(L10n.t("home_favorites")).font(.headline).padding(.top, 8)
                        SectionCard(padding: 0) {
                            ForEach(model.favorites, id: \.self) { path in
                                Button {
                                    model.open(URL(fileURLWithPath: path))
                                } label: {
                                    HStack {
                                        Image(systemName: "star.fill").foregroundStyle(palette.accent)
                                        VStack(alignment: .leading) {
                                            Text(URL(fileURLWithPath: path).lastPathComponent)
                                            Text(path).font(.caption).foregroundStyle(palette.inkSoft).lineLimit(1)
                                        }
                                        Spacer()
                                    }
                                    .padding(.horizontal, 20)
                                    .padding(.vertical, 14)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }

                    Button(L10n.t("action_pick_folder")) { picking = true }
                        .padding(.top, 8)
                }
                .padding(20)
            }
            .background(palette.ground.ignoresSafeArea())
            .navigationBarHidden(true)
            .navigationDestination(for: URL.self) { url in
                FolderView(directory: url)
                    .onAppear {
                        if model.filesPath.last != url {
                            // Keep the shared path in sync when a NavigationLink pushes a folder.
                            if let idx = model.filesPath.firstIndex(of: url) {
                                model.filesPath = Array(model.filesPath.prefix(idx + 1))
                            } else {
                                model.filesPath.append(url)
                            }
                        }
                    }
            }
            .fileImporter(isPresented: $picking, allowedContentTypes: [.folder], allowsMultipleSelection: false) { result in
                if case .success(let urls) = result, let url = urls.first {
                    model.rememberExternal(url: url)
                }
            }
            .sheet(isPresented: $showLive) {
                LiveView()
            }
        }
    }

    private func volumeCard(title: String, subtitle: String, icon: String, stats: VolumeStats?, enabled: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            SectionCard {
                Image(systemName: icon).font(.title2)
                Text(title).font(.title3.weight(.semibold)).padding(.top, 10)
                Text(subtitle).font(.caption).foregroundStyle(palette.inkSoft)
                if let stats {
                    let used = SizeFormat.split(stats.used)
                    HStack(alignment: .firstTextBaseline, spacing: 4) {
                        Text(used.0).font(.largeTitle.weight(.semibold)).monospacedDigit()
                        Text(used.1).foregroundStyle(palette.inkSoft)
                    }
                    .padding(.top, 8)
                    Text(L10n.t("cockpit_of_total", SizeFormat.format(stats.total)))
                        .font(.caption)
                        .foregroundStyle(palette.inkSoft)
                    TickBar(fraction: stats.fraction, ticks: 16)
                        .padding(.top, 8)
                    Text(L10n.t("vol_free", SizeFormat.format(stats.free)))
                        .font(.caption)
                        .padding(.top, 4)
                }
            }
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct LiveView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @Environment(\.dismiss) private var dismiss
    @State private var preview: FileItem?

    var body: some View {
        let media = model.store.walkFiles(roots: model.accessibleRoots, showHidden: false)
            .filter { $0.category == .image || $0.category == .video }
            .sorted { $0.modified > $1.modified }
        NavigationStack {
            Group {
                if media.isEmpty {
                    Text(L10n.t("live_empty")).foregroundStyle(palette.inkSoft)
                } else {
                    ScrollView {
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 96), spacing: 8)], spacing: 8) {
                            ForEach(media) { item in
                                Button { preview = item } label: {
                                    ThumbnailView(item: item)
                                        .frame(height: 96)
                                        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                                }
                            }
                        }
                        .padding(16)
                    }
                }
            }
            .background(palette.ground.ignoresSafeArea())
            .navigationTitle(L10n.t("live_title"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_close")) { dismiss() }
                }
            }
            .fullScreenCover(item: $preview) { item in
                ViewerHost(item: item, siblings: media)
            }
        }
    }
}
