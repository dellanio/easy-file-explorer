import SwiftUI

struct CockpitView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @State private var showUsage = false

    var body: some View {
        let volume = model.store.deviceVolume()
        let ram = model.store.ramUsage()
        let categories = model.store.categoryUsage(roots: model.accessibleRoots)
        let used = SizeFormat.split(volume.used)
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    HStack(spacing: 10) {
                        Image(systemName: "folder.fill")
                            .font(.title2)
                        Text(L10n.t("app_name"))
                            .font(.title2.weight(.semibold))
                    }
                    .padding(.bottom, 4)

                    SectionCard {
                        Text(L10n.t("block_internal_sub"))
                            .font(.headline)
                        StorageDial(
                            fraction: volume.fraction,
                            number: used.0,
                            unit: used.1,
                            caption: L10n.t("cockpit_of_total", SizeFormat.format(volume.total))
                        )
                        .padding(.horizontal, 12)
                        .padding(.top, 8)
                        Text(L10n.t("vol_free", SizeFormat.format(volume.free)))
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.top, 8)
                    }

                    SectionCard {
                        Text(L10n.t("cockpit_ram"))
                            .font(.subheadline)
                            .foregroundStyle(palette.inkSoft)
                        let ramSplit = SizeFormat.split(ram.used)
                        HStack(alignment: .firstTextBaseline, spacing: 4) {
                            Text(ramSplit.0).font(.largeTitle.weight(.semibold)).monospacedDigit()
                            Text(ramSplit.1).foregroundStyle(palette.inkSoft)
                        }
                        Text(L10n.t("cockpit_of_total", SizeFormat.format(ram.total)))
                            .font(.caption)
                            .foregroundStyle(palette.inkSoft)
                        TickBar(fraction: ram.total > 0 ? Double(ram.used) / Double(ram.total) : 0)
                            .padding(.top, 8)
                    }

                    SectionCard {
                        Text(L10n.t("cockpit_categories"))
                            .font(.headline)
                        if categories.isEmpty {
                            Text(L10n.t("items_none")).foregroundStyle(palette.inkSoft)
                        } else {
                            let total = max(categories.reduce(Int64(0)) { $0 + $1.1 }, 1)
                            ForEach(categories, id: \.0) { cat, size in
                                VStack(alignment: .leading, spacing: 6) {
                                    HStack {
                                        Text(L10n.t(cat.labelKey))
                                        Spacer()
                                        Text(SizeFormat.format(size)).foregroundStyle(palette.inkSoft)
                                    }
                                    .font(.subheadline)
                                    TickBar(fraction: Double(size) / Double(total), ticks: 32, height: 10)
                                }
                                .padding(.top, 8)
                            }
                        }
                    }

                    SectionCard {
                        Text(L10n.t("cockpit_scan_title")).font(.headline)
                        if model.folderScan.isEmpty {
                            Text(L10n.t("cockpit_sandbox"))
                                .font(.caption)
                                .foregroundStyle(palette.inkSoft)
                        } else {
                            ForEach(model.folderScan.prefix(6), id: \.0.id) { item, size in
                                HStack {
                                    Text(item.name)
                                    Spacer()
                                    Text(SizeFormat.format(size)).foregroundStyle(palette.inkSoft)
                                }
                                .font(.subheadline)
                            }
                        }
                        Button(L10n.t("cockpit_scan_now")) {
                            model.scanFolders()
                            showUsage = true
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(palette.ink)
                        .padding(.top, 8)
                    }

                    Button {
                        model.tab = .clean
                    } label: {
                        SectionCard {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(L10n.t("cockpit_free_up")).font(.headline)
                                    Text(L10n.t("clean_not_analyzed"))
                                        .font(.caption)
                                        .foregroundStyle(palette.inkSoft)
                                }
                                Spacer()
                                Image(systemName: "chevron.right")
                                    .foregroundStyle(palette.inkSoft)
                            }
                        }
                    }
                    .buttonStyle(.plain)
                }
                .padding(20)
            }
            .background(palette.ground.ignoresSafeArea())
            .navigationBarHidden(true)
            .sheet(isPresented: $showUsage) {
                UsageView()
            }
        }
    }
}

struct UsageView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            List {
                ForEach(model.folderScan, id: \.0.id) { item, size in
                    Button {
                        dismiss()
                        model.open(item.url)
                    } label: {
                        HStack {
                            Image(systemName: item.category.symbol)
                            Text(item.name)
                            Spacer()
                            Text(SizeFormat.format(size)).foregroundStyle(palette.inkSoft)
                        }
                    }
                }
            }
            .navigationTitle(L10n.t("usage_title"))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_close")) { dismiss() }
                }
            }
        }
    }
}
