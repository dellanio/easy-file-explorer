import Foundation
import UIKit
import PDFKit

enum SampleData {
    static let seededKey = "llanio.sample.seeded.v1"

    static func seedIfNeeded(into documents: URL) {
        let fm = FileManager.default
        let folders = ["Download", "DCIM", "Pictures", "Documents", "Music", "Movies"]
        for name in folders {
            try? fm.createDirectory(at: documents.appendingPathComponent(name), withIntermediateDirectories: true)
        }
        if UserDefaults.standard.bool(forKey: seededKey) { return }

        writeText("Welcome to Llanio Files on iOS.\nThis folder lives in the app sandbox.\n", to: documents.appendingPathComponent("Documents/readme.txt"))
        writeText("{\n  \"app\": \"Llanio Files\",\n  \"platform\": \"iOS\"\n}\n", to: documents.appendingPathComponent("Documents/info.json"))
        writeText("name,size\nreadme.txt,64\n", to: documents.appendingPathComponent("Download/files.csv"))
        writeText("Temporary leftover\n", to: documents.appendingPathComponent("Download/unfinished.tmp"))
        writeText("duplicate copy\n", to: documents.appendingPathComponent("Documents/notes.txt"))
        writeText("duplicate copy\n", to: documents.appendingPathComponent("Download/notes.txt"))
        try? fm.createDirectory(at: documents.appendingPathComponent("Documents/Empty"), withIntermediateDirectories: true)

        writePNG(color: UIColor(red: 0.90, green: 0.20, blue: 0.18, alpha: 1), label: "Sunset", to: documents.appendingPathComponent("Pictures/sunset.png"))
        writePNG(color: UIColor(red: 0.15, green: 0.35, blue: 0.70, alpha: 1), label: "Harbor", to: documents.appendingPathComponent("Pictures/harbor.png"))
        writePNG(color: UIColor(red: 0.20, green: 0.55, blue: 0.35, alpha: 1), label: "Camera", to: documents.appendingPathComponent("DCIM/IMG_0001.png"))
        writePDF(to: documents.appendingPathComponent("Documents/manual.pdf"))
        writeWAV(to: documents.appendingPathComponent("Music/tone.wav"))

        let old = documents.appendingPathComponent("Download/old-receipt.txt")
        writeText("old download\n", to: old)
        try? fm.setAttributes([.modificationDate: Date().addingTimeInterval(-100 * 24 * 3600)], ofItemAtPath: old.path)

        UserDefaults.standard.set(true, forKey: seededKey)
    }

    private static func writeText(_ text: String, to url: URL) {
        try? text.data(using: .utf8)?.write(to: url)
    }

    private static func writePNG(color: UIColor, label: String, to url: URL) {
        let size = CGSize(width: 800, height: 600)
        let renderer = UIGraphicsImageRenderer(size: size)
        let image = renderer.image { ctx in
            color.setFill()
            ctx.fill(CGRect(origin: .zero, size: size))
            let attrs: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: 64, weight: .semibold),
                .foregroundColor: UIColor.white,
            ]
            let text = label as NSString
            let textSize = text.size(withAttributes: attrs)
            text.draw(at: CGPoint(x: (size.width - textSize.width) / 2, y: (size.height - textSize.height) / 2), withAttributes: attrs)
        }
        try? image.pngData()?.write(to: url)
    }

    private static func writePDF(to url: URL) {
        let page = CGRect(x: 0, y: 0, width: 612, height: 792)
        let renderer = UIGraphicsPDFRenderer(bounds: page)
        let data = renderer.pdfData { ctx in
            ctx.beginPage()
            let title = "Llanio Files" as NSString
            title.draw(at: CGPoint(x: 72, y: 72), withAttributes: [
                .font: UIFont.systemFont(ofSize: 28, weight: .semibold),
            ])
            let body = "Sample PDF generated on first launch so the built-in viewer has a document to open." as NSString
            body.draw(in: CGRect(x: 72, y: 120, width: 468, height: 200), withAttributes: [
                .font: UIFont.systemFont(ofSize: 16),
            ])
        }
        try? data.write(to: url)
    }

    private static func writeWAV(to url: URL) {
        let sampleRate = 22050
        let seconds = 1
        let samples = sampleRate * seconds
        var data = Data()
        func append(_ s: String) { data.append(contentsOf: s.utf8) }
        func append32(_ v: UInt32) { var x = v.littleEndian; withUnsafeBytes(of: &x) { data.append(contentsOf: $0) } }
        func append16(_ v: UInt16) { var x = v.littleEndian; withUnsafeBytes(of: &x) { data.append(contentsOf: $0) } }
        append("RIFF")
        append32(UInt32(36 + samples * 2))
        append("WAVE")
        append("fmt ")
        append32(16)
        append16(1)
        append16(1)
        append32(UInt32(sampleRate))
        append32(UInt32(sampleRate * 2))
        append16(2)
        append16(16)
        append("data")
        append32(UInt32(samples * 2))
        for i in 0..<samples {
            let value = Int16(sin(2 * Double.pi * 440 * Double(i) / Double(sampleRate)) * 8000)
            var x = value.littleEndian
            withUnsafeBytes(of: &x) { data.append(contentsOf: $0) }
        }
        try? data.write(to: url)
    }
}
