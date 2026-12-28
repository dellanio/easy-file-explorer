import SwiftUI

struct RootView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        @Bindable var model = model
        let palette = scheme == .dark ? Palette.dark : Palette.light
        TabView(selection: $model.tab) {
            CockpitView()
                .tabItem { Label(L10n.t("nav_cockpit"), systemImage: Tab.cockpit.symbol) }
                .tag(Tab.cockpit)
                .accessibilityIdentifier("tab.cockpit")
            FilesHomeView()
                .tabItem { Label(L10n.t("nav_files"), systemImage: Tab.files.symbol) }
                .tag(Tab.files)
                .accessibilityIdentifier("tab.files")
            FindView()
                .tabItem { Label(L10n.t("nav_find"), systemImage: Tab.find.symbol) }
                .tag(Tab.find)
                .accessibilityIdentifier("tab.find")
            CleanView()
                .tabItem { Label(L10n.t("nav_clean"), systemImage: Tab.clean.symbol) }
                .tag(Tab.clean)
                .accessibilityIdentifier("tab.clean")
            SettingsView()
                .tabItem { Label(L10n.t("nav_settings"), systemImage: Tab.settings.symbol) }
                .tag(Tab.settings)
                .accessibilityIdentifier("tab.settings")
        }
        .tint(palette.ink)
        .environment(\.palette, palette)
        .overlay(alignment: .bottom) {
            if let banner = model.banner {
                Text(banner)
                    .font(.subheadline.weight(.medium))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(.ultraThinMaterial)
                    .clipShape(Capsule())
                    .padding(.bottom, 64)
            }
        }
    }
}
