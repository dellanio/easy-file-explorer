import SwiftUI
import UIKit
import PDFKit
import AVKit
import QuickLook

struct ViewerHost: View {
    let item: FileItem
    var siblings: [FileItem] = []
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Group {
                switch ViewerKind.of(item.name) {
                case .image:
                    ImageViewer(item: item, siblings: siblings.filter { ViewerKind.of($0.name) == .image })
                case .pdf:
                    PDFViewer(url: item.url)
                case .text:
                    TextViewer(url: item.url)
                case .media:
                    MediaViewer(url: item.url)
                case .other:
                    QuickLookViewer(url: item.url)
                }
            }
            .navigationTitle(item.name)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.t("action_close")) { dismiss() }
                }
                ToolbarItem(placement: .primaryAction) {
                    ShareLink(item: item.url) {
                        Image(systemName: "square.and.arrow.up")
                    }
                }
            }
        }
    }
}

struct ImageViewer: View {
    let item: FileItem
    let siblings: [FileItem]
    @State private var index: Int = 0
    @State private var scale: CGFloat = 1

    var body: some View {
        let current = siblings.indices.contains(index) ? siblings[index] : item
        TabView(selection: $index) {
            ForEach(Array(siblings.enumerated()), id: \.offset) { i, file in
                ZoomableImage(url: file.url, scale: $scale)
                    .tag(i)
            }
        }
        .tabViewStyle(.page(indexDisplayMode: .automatic))
        .background(Color.black.ignoresSafeArea())
        .onAppear {
            index = siblings.firstIndex(of: item) ?? 0
        }
        .navigationTitle(current.name)
    }
}

struct ZoomableImage: View {
    let url: URL
    @Binding var scale: CGFloat

    var body: some View {
        GeometryReader { geo in
            if let image = UIImage(contentsOfFile: url.path) {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFit()
                    .scaleEffect(scale)
                    .frame(width: geo.size.width, height: geo.size.height)
                    .gesture(MagnificationGesture().onChanged { scale = max(1, $0) }.onEnded { _ in if scale < 1.05 { scale = 1 } })
                    .onTapGesture(count: 2) { scale = scale > 1 ? 1 : 2.5 }
            }
        }
    }
}

struct PDFViewer: View {
    let url: URL
    var body: some View {
        PDFKitView(url: url)
    }
}

struct PDFKitView: UIViewRepresentable {
    let url: URL
    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.autoScales = true
        view.document = PDFDocument(url: url)
        return view
    }
    func updateUIView(_ uiView: PDFView, context: Context) {}
}

struct TextViewer: View {
    let url: URL
    var body: some View {
        let preview = readText(url)
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if preview.truncated {
                    Text(L10n.t("viewer_text_cut")).font(.caption).foregroundStyle(.secondary)
                }
                Text(preview.text)
                    .font(.system(.body, design: .monospaced))
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding()
        }
    }

    private func readText(_ url: URL) -> (text: String, truncated: Bool) {
        guard let data = try? Data(contentsOf: url) else { return ("", false) }
        let limit = 1_000_000
        let slice = data.prefix(limit)
        let text = String(decoding: slice, as: UTF8.self)
        return (text, data.count > limit)
    }
}

struct MediaViewer: View {
    let url: URL
    @State private var player: AVPlayer?

    var body: some View {
        VideoPlayer(player: player)
            .onAppear { player = AVPlayer(url: url) }
            .onDisappear { player?.pause() }
            .ignoresSafeArea(edges: .bottom)
    }
}

struct QuickLookViewer: UIViewControllerRepresentable {
    let url: URL
    func makeUIViewController(context: Context) -> QLPreviewController {
        let controller = QLPreviewController()
        controller.dataSource = context.coordinator
        return controller
    }
    func updateUIViewController(_ uiViewController: QLPreviewController, context: Context) {}
    func makeCoordinator() -> Coordinator { Coordinator(url: url) }

    final class Coordinator: NSObject, QLPreviewControllerDataSource {
        let url: URL
        init(url: URL) { self.url = url }
        func numberOfPreviewItems(in controller: QLPreviewController) -> Int { 1 }
        func previewController(_ controller: QLPreviewController, previewItemAt index: Int) -> QLPreviewItem { url as QLPreviewItem }
    }
}
