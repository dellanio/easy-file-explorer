import SwiftUI

@main
struct LlanioFilesApp: App {
    @State private var model = AppModel()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(model)
                .preferredColorScheme(model.colorScheme)
                .onAppear { model.applyTheme() }
        }
    }
}
