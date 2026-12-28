import SwiftUI

struct FindView: View {
    @Environment(AppModel.self) private var model
    @Environment(\.palette) private var palette
    @State private var query = ""
    @State private var preview: FileItem?

    var body: some View {
        let results = model.search(query: query)
        NavigationStack {
            VStack(alignment: .leading, spacing: 12) {
                Text(L10n.t("nav_find")).font(.largeTitle.weight(.semibold)).padding(.horizontal, 20)
                TextField(L10n.t("find_hint"), text: $query)
                    .textFieldStyle(.roundedBorder)
                    .padding(.horizontal, 20)
                    .accessibilityIdentifier("find.field")
                if query.isEmpty {
                    Text(L10n.t("find_recent"))
                        .font(.headline)
                        .padding(.horizontal, 20)
                }
                if results.isEmpty {
                    Spacer()
                    Text(L10n.t("search_none")).foregroundStyle(palette.inkSoft).frame(maxWidth: .infinity)
                    Spacer()
                } else {
                    List(results) { item in
                        Button {
                            preview = item
                        } label: {
                            FileRow(item: item, selected: false, selecting: false)
                        }
                        .listRowBackground(palette.card)
                        .swipeActions {
                            Button(L10n.t("qa_documents")) {
                                model.open(item.url.deletingLastPathComponent())
                            }
                        }
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .padding(.top, 12)
            .background(palette.ground.ignoresSafeArea())
            .navigationBarHidden(true)
            .fullScreenCover(item: $preview) { item in
                ViewerHost(item: item, siblings: results)
            }
        }
    }
}
