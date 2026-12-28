import SwiftUI

enum ThemeMode: String, CaseIterable, Identifiable {
    case system, light, dark
    var id: String { rawValue }
}

struct Palette {
    let ground: Color
    let card: Color
    let ink: Color
    let inkSoft: Color
    let hairline: Color
    let track: Color
    let accent: Color
    let accentText: Color

    static let light = Palette(
        ground: Color(red: 238/255, green: 239/255, blue: 241/255),
        card: .white,
        ink: Color(red: 17/255, green: 17/255, blue: 17/255),
        inkSoft: Color(red: 95/255, green: 96/255, blue: 102/255),
        hairline: Color(red: 221/255, green: 222/255, blue: 226/255),
        track: Color(red: 228/255, green: 229/255, blue: 233/255),
        accent: Color(red: 229/255, green: 50/255, blue: 45/255),
        accentText: Color(red: 196/255, green: 32/255, blue: 27/255)
    )

    static let dark = Palette(
        ground: Color(red: 14/255, green: 14/255, blue: 16/255),
        card: Color(red: 26/255, green: 26/255, blue: 29/255),
        ink: Color(red: 242/255, green: 242/255, blue: 243/255),
        inkSoft: Color(red: 163/255, green: 164/255, blue: 170/255),
        hairline: Color(red: 44/255, green: 44/255, blue: 49/255),
        track: Color(red: 42/255, green: 42/255, blue: 47/255),
        accent: Color(red: 255/255, green: 90/255, blue: 82/255),
        accentText: Color(red: 255/255, green: 90/255, blue: 82/255)
    )
}

private struct PaletteKey: EnvironmentKey {
    static let defaultValue = Palette.light
}

extension EnvironmentValues {
    var palette: Palette {
        get { self[PaletteKey.self] }
        set { self[PaletteKey.self] = newValue }
    }
}

struct SectionCard<Content: View>: View {
    @Environment(\.palette) private var palette
    var padding: CGFloat = 20
    @ViewBuilder var content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            content()
        }
        .padding(padding)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(palette.card)
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .shadow(color: .black.opacity(0.04), radius: 1, y: 1)
    }
}

struct TickBar: View {
    @Environment(\.palette) private var palette
    var fraction: Double
    var ticks: Int = 24
    var height: CGFloat = 14

    var body: some View {
        let used = Int((min(max(fraction, 0), 1) * Double(ticks)).rounded())
        HStack(alignment: .bottom, spacing: 2) {
            ForEach(0..<ticks, id: \.self) { i in
                Capsule()
                    .fill(i == used && used > 0 && used < ticks ? palette.accent : (i < used ? palette.ink : palette.track))
                    .frame(width: 2, height: i % 4 == 0 ? height : height * 0.65)
            }
        }
        .frame(height: height, alignment: .bottom)
        .accessibilityLabel(Text("\(Int((fraction * 100).rounded()))%"))
    }
}

struct StorageDial: View {
    @Environment(\.palette) private var palette
    var fraction: Double
    var number: String
    var unit: String
    var caption: String

    var body: some View {
        ZStack {
            Canvas { context, size in
                let ticks = 72
                let center = CGPoint(x: size.width / 2, y: size.height / 2)
                let radius = min(size.width, size.height) / 2 - 8
                let used = Int((min(max(fraction, 0), 1) * Double(ticks)).rounded())
                for i in 0..<ticks {
                    let angle = Angle.degrees(-225 + (270.0 * Double(i) / Double(ticks - 1)))
                    let long = i % 6 == 0
                    let inner = radius - (long ? 16 : 10)
                    let start = CGPoint(
                        x: center.x + inner * CGFloat(cos(angle.radians)),
                        y: center.y + inner * CGFloat(sin(angle.radians))
                    )
                    let end = CGPoint(
                        x: center.x + radius * CGFloat(cos(angle.radians)),
                        y: center.y + radius * CGFloat(sin(angle.radians))
                    )
                    var path = Path()
                    path.move(to: start)
                    path.addLine(to: end)
                    let color: Color = i == used && used > 0 && used < ticks ? palette.accent : (i < used ? palette.ink : palette.track)
                    context.stroke(path, with: .color(color), lineWidth: long ? 2.4 : 1.6)
                }
            }
            VStack(spacing: 2) {
                HStack(alignment: .firstTextBaseline, spacing: 4) {
                    Text(number)
                        .font(.system(size: 56, weight: .semibold, design: .default))
                        .monospacedDigit()
                        .tracking(-1.5)
                    Text(unit)
                        .font(.title3.weight(.semibold))
                        .foregroundStyle(palette.inkSoft)
                }
                Text(caption)
                    .font(.caption)
                    .foregroundStyle(palette.inkSoft)
            }
        }
        .aspectRatio(1, contentMode: .fit)
        .accessibilityLabel(Text("\(number) \(unit) \(caption)"))
    }
}

struct SegmentedPill<Value: Hashable>: View {
    @Environment(\.palette) private var palette
    let options: [(Value, String)]
    @Binding var selection: Value

    var body: some View {
        HStack(spacing: 4) {
            ForEach(options, id: \.0) { value, label in
                Button {
                    selection = value
                } label: {
                    Text(label)
                        .font(.subheadline.weight(.medium))
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(selection == value ? palette.ink : Color.clear)
                        .foregroundStyle(selection == value ? palette.card : palette.ink)
                        .clipShape(Capsule())
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4)
        .background(palette.track)
        .clipShape(Capsule())
    }
}
