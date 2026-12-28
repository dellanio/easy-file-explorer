import SwiftUI

struct CleanView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @State private var group: CleanGroup?
    @State private var showTrash = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(L10n.t("nav_clean")).font(.largeTitle.weight(.semibold))
                    SectionCard {
                        Text(L10n.t("clean_total")).font(.headline)
                        let total = freeable
                        let split = SizeFormat.split(total)
                        HStack(alignment: .firstTextBaseline) {
                                Text(split.0).font(.largeTitle.weight(.semibold)).monospacedDigit()
                            Text(split.1).foregroundStyle(palette.inkSoft)
                        }
                        if model.analyzing {
                            Text(L10n.t("clean_analyzing")).foregroundStyle(palette.inkSoft)
                        } else if !model.analyzed {
                            Text(L10n.t("clean_not_analyzed")).font(.caption).foregroundStyle(palette.inkSoft)
                        }
                        Button(L10n.t("clean_analyze")) { model.runClean() }
                            .buttonStyle(.borderedProminent)
                            .tint(palette.ink)
                            .accessibilityIdentifier("clean.analyze")
                    }

                    if model.analyzed {
                        ForEach(CleanGroup.allCases) { g in
                            let items = model.cleanResults[g] ?? []
                            Button { group = g } label: {
                                SectionCard {
                                    HStack {
                                        VStack(alignment: .leading, spacing: 4) {
                                            Text(L10n.t(g.titleKey)).font(.headline)
                                            Text(L10n.t(g.bodyKey)).font(.caption).foregroundStyle(palette.inkSoft)
                                            Text(items.isEmpty ? L10n.t("clean_nothing") : L10n.t("items_count", items.filter { !$0.kept }.count))
                                                .font(.caption.weight(.medium))
                                        }
                                        Spacer()
                                        Image(systemName: "chevron.right").foregroundStyle(palette.inkSoft)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                        }
                    }

                    Button { showTrash = true } label: {
                        SectionCard {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(L10n.t("trash_title")).font(.headline)
                                    Text(L10n.t("trash_retention", model.retentionDays))
                                        .font(.caption)
                                        .foregroundStyle(palette.inkSoft)
                                }
                                Spacer()
                                Text("\(model.store.listTrash().count)")
                                Image(systemName: "chevron.right").foregroundStyle(palette.inkSoft)
                            }
                        }
                    }
                    .buttonStyle(.plain)
                    .accessibilityIdentifier("clean.trash")
                }
                .padding(20)
            }
            .background(palette.ground.ignoresSafeArea())
            .navigationBarHidden(true)
            .sheet(item: $group) { g in
                CleanReviewView(group: g)
            }
            .sheet(isPresented: $showTrash) {
                TrashView()
            }
        }
    }

    private var freeable: Int64 {
        CleanGroup.allCases.reduce(0) { sum, g in
            sum + (model.cleanResults[g] ?? []).filter { !$0.kept }.reduce(0) { $0 + ($1.item.isDirectory ? model.store.directorySize($1.item.url) : $1.item.size) }
        }
    }
}

struct CleanReviewView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    let group: CleanGroup
    @State private var selected: Set<String> = []

    var body: some View {
        let items = model.cleanResults[group] ?? []
        NavigationStack {
            List(items) { candidate in
                HStack {
                    FileRow(item: candidate.item, selected: selected.contains(candidate.id), selecting: true)
                    if candidate.kept {
                        Text(L10n.t("sort_date")).font(.caption2)
                    }
                }
                .contentShape(Rectangle())
                .onTapGesture {
                    guard !candidate.kept else { return }
                    if selected.contains(candidate.id) { selected.remove(candidate.id) } else { selected.insert(candidate.id) }
                }
                .onAppear {
                    if !candidate.kept { selected.insert(candidate.id) }
                }
            }
            .navigationTitle(L10n.t(group.titleKey))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_close")) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(L10n.t("review_move_trash")) {
                        let chosen = items.filter { selected.contains($0.id) }.map(\.item)
                        _ = try? model.store.trash(chosen)
                        model.runClean()
                        dismiss()
                    }
                    .disabled(selected.isEmpty)
                }
            }
        }
    }
}

struct TrashView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @Environment(\.dismiss) private var dismiss
    @State private var entries: [TrashEntry] = []

    var body: some View {
        NavigationStack {
            Group {
                if entries.isEmpty {
                    Text(L10n.t("trash_none")).foregroundStyle(palette.inkSoft)
                } else {
                    List(entries) { entry in
                        HStack {
                            VStack(alignment: .leading) {
                                Text(entry.name)
                                Text(SizeFormat.format(entry.size)).font(.caption).foregroundStyle(palette.inkSoft)
                            }
                            Spacer()
                            Button(L10n.t("trash_restore")) {
                                try? model.store.restore(entry)
                                entries = model.store.listTrash()
                            }
                        }
                    }
                }
            }
            .navigationTitle(L10n.t("trash_title"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_close")) { dismiss() }
                }
                ToolbarItem(placement: .destructiveAction) {
                    Button(L10n.t("trash_empty_action")) {
                        try? model.store.emptyTrash()
                        entries = []
                    }
                    .disabled(entries.isEmpty)
                }
            }
            .onAppear { entries = model.store.listTrash() }
        }
    }
}
