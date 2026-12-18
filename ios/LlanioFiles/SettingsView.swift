import SwiftUI

struct SettingsView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette

    var body: some View {
        @Bindable var model = model
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    Text(L10n.t("nav_settings")).font(.largeTitle.weight(.semibold))
                    SectionCard {
                        Text(L10n.t("settings_theme")).font(.headline)
                        SegmentedPill(
                            options: [
                                (.system, L10n.t("theme_system")),
                                (.light, L10n.t("theme_light")),
                                (.dark, L10n.t("theme_dark")),
                            ],
                            selection: $model.themeMode
                        )
                        .padding(.top, 8)
                        .onChange(of: model.themeMode) { _, _ in model.applyTheme() }
                    }
                    SectionCard {
                        Text(L10n.t("settings_browsing")).font(.headline)
                        Toggle(L10n.t("view_grid"), isOn: $model.gridView)
                        Toggle(L10n.t("action_show_hidden"), isOn: $model.showHidden)
                    }
                    SectionCard {
                        Text(L10n.t("settings_trash")).font(.headline)
                        Picker(L10n.t("settings_retention"), selection: $model.retentionDays) {
                            Text(L10n.t("days_count", 7)).tag(7)
                            Text(L10n.t("days_count", 30)).tag(30)
                            Text(L10n.t("days_count", 90)).tag(90)
                        }
                    }
                    SectionCard {
                        Text(L10n.t("settings_about")).font(.headline)
                        Text(L10n.t("about_version", "1.0.0"))
                        Text(L10n.t("about_privacy")).font(.caption).foregroundStyle(palette.inkSoft)
                        Text(L10n.t("about_sandbox")).font(.caption).foregroundStyle(palette.inkSoft)
                    }
                }
                .padding(20)
            }
            .background(palette.ground.ignoresSafeArea())
            .navigationBarHidden(true)
        }
    }
}
