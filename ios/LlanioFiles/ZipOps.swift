import Foundation
import zlib

enum ZipOps {
    static func compress(items: [URL], to destination: URL) throws {
        var entries: [(name: String, data: Data, date: Date)] = []
        for item in items {
            try collect(item, prefix: item.lastPathComponent, into: &entries)
        }
        var output = Data()
        var centrals: [Data] = []
        var offset: UInt32 = 0
        for entry in entries {
            let nameData = Data(entry.name.utf8)
            let crc = crc32(of: entry.data)
            let local = localHeader(name: nameData, crc: crc, size: UInt32(entry.data.count), date: entry.date)
            output.append(local)
            output.append(entry.data)
            centrals.append(centralHeader(name: nameData, crc: crc, size: UInt32(entry.data.count), date: entry.date, offset: offset))
            offset = UInt32(output.count)
        }
        let centralStart = UInt32(output.count)
        for c in centrals { output.append(c) }
        let centralSize = UInt32(output.count) - centralStart
        output.append(endRecord(count: UInt16(entries.count), size: centralSize, offset: centralStart))
        try output.write(to: destination, options: .atomic)
    }

    static func extract(zip: URL, to directory: URL) throws {
        let data = try Data(contentsOf: zip)
        var offset = 0
        let fm = FileManager.default
        while offset + 30 <= data.count {
            let sig = data.u32(offset)
            if sig == 0x02014b50 || sig == 0x06054b50 { break }
            guard sig == 0x04034b50 else { throw FileOpError.io }
            let method = data.u16(offset + 8)
            let compSize = Int(data.u32(offset + 18))
            let nameLen = Int(data.u16(offset + 26))
            let extraLen = Int(data.u16(offset + 28))
            let nameStart = offset + 30
            let nameEnd = nameStart + nameLen
            guard nameEnd + extraLen + compSize <= data.count else { throw FileOpError.io }
            let name = String(data: data.subdata(in: nameStart..<nameEnd), encoding: .utf8) ?? ""
            if name.contains("..") || name.hasPrefix("/") { throw FileOpError.io }
            let payloadStart = nameEnd + extraLen
            let payload = data.subdata(in: payloadStart..<(payloadStart + compSize))
            let dest = directory.appendingPathComponent(name)
            let destPath = dest.standardizedFileURL.path
            let rootPath = directory.standardizedFileURL.path
            guard destPath == rootPath || destPath.hasPrefix(rootPath + "/") else { throw FileOpError.io }
            if name.hasSuffix("/") {
                try fm.createDirectory(at: dest, withIntermediateDirectories: true)
            } else {
                try fm.createDirectory(at: dest.deletingLastPathComponent(), withIntermediateDirectories: true)
                let bytes: Data
                if method == 0 {
                    bytes = payload
                } else if method == 8 {
                    bytes = try inflateRaw(payload)
                } else {
                    throw FileOpError.io
                }
                try bytes.write(to: dest, options: .atomic)
            }
            offset = payloadStart + compSize
        }
    }

    private static func collect(_ url: URL, prefix: String, into entries: inout [(name: String, data: Data, date: Date)]) throws {
        var isDir: ObjCBool = false
        FileManager.default.fileExists(atPath: url.path, isDirectory: &isDir)
        let values = try url.resourceValues(forKeys: [.contentModificationDateKey])
        let date = values.contentModificationDate ?? Date()
        if isDir.boolValue {
            entries.append((prefix.hasSuffix("/") ? prefix : prefix + "/", Data(), date))
            let children = try FileManager.default.contentsOfDirectory(at: url, includingPropertiesForKeys: [.isDirectoryKey], options: [])
            for child in children {
                try collect(child, prefix: prefix + "/" + child.lastPathComponent, into: &entries)
            }
        } else {
            entries.append((prefix, try Data(contentsOf: url), date))
        }
    }

    private static func crc32(of data: Data) -> UInt32 {
        data.withUnsafeBytes { ptr in
            let buf = ptr.bindMemory(to: UInt8.self)
            return UInt32(zlib.crc32(0, buf.baseAddress, uInt(data.count)))
        }
    }

    private static func dosDate(_ date: Date) -> (UInt16, UInt16) {
        let c = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute, .second], from: date)
        let year = UInt16(max((c.year ?? 1980) - 1980, 0))
        let month = UInt16(c.month ?? 1)
        let day = UInt16(c.day ?? 1)
        let hour = UInt16(c.hour ?? 0)
        let minute = UInt16(c.minute ?? 0)
        let second = UInt16((c.second ?? 0) / 2)
        let d = (year << 9) | (month << 5) | day
        let t = (hour << 11) | (minute << 5) | second
        return (t, d)
    }

    private static func localHeader(name: Data, crc: UInt32, size: UInt32, date: Date) -> Data {
        let (t, d) = dosDate(date)
        var out = Data()
        out.append(u32: 0x04034b50)
        out.append(u16: 20)
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u16: t)
        out.append(u16: d)
        out.append(u32: crc)
        out.append(u32: size)
        out.append(u32: size)
        out.append(u16: UInt16(name.count))
        out.append(u16: 0)
        out.append(name)
        return out
    }

    private static func centralHeader(name: Data, crc: UInt32, size: UInt32, date: Date, offset: UInt32) -> Data {
        let (t, d) = dosDate(date)
        var out = Data()
        out.append(u32: 0x02014b50)
        out.append(u16: 20)
        out.append(u16: 20)
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u16: t)
        out.append(u16: d)
        out.append(u32: crc)
        out.append(u32: size)
        out.append(u32: size)
        out.append(u16: UInt16(name.count))
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u32: 0)
        out.append(u32: offset)
        out.append(name)
        return out
    }

    private static func endRecord(count: UInt16, size: UInt32, offset: UInt32) -> Data {
        var out = Data()
        out.append(u32: 0x06054b50)
        out.append(u16: 0)
        out.append(u16: 0)
        out.append(u16: count)
        out.append(u16: count)
        out.append(u32: size)
        out.append(u32: offset)
        out.append(u16: 0)
        return out
    }

    private static func inflateRaw(_ data: Data) throws -> Data {
        var stream = z_stream()
        var status = inflateInit2_(&stream, -MAX_WBITS, ZLIB_VERSION, Int32(MemoryLayout<z_stream>.size))
        guard status == Z_OK else { throw FileOpError.io }
        defer { inflateEnd(&stream) }
        var output = Data()
        let chunk = 64 * 1024
        try data.withUnsafeBytes { src in
            stream.next_in = UnsafeMutablePointer<Bytef>(mutating: src.bindMemory(to: Bytef.self).baseAddress)
            stream.avail_in = uInt(data.count)
            var buffer = [UInt8](repeating: 0, count: chunk)
            repeat {
                status = buffer.withUnsafeMutableBytes { dst -> Int32 in
                    stream.next_out = dst.bindMemory(to: Bytef.self).baseAddress
                    stream.avail_out = uInt(chunk)
                    return inflate(&stream, Z_NO_FLUSH)
                }
                let produced = chunk - Int(stream.avail_out)
                if produced > 0 { output.append(contentsOf: buffer.prefix(produced)) }
            } while status == Z_OK
        }
        guard status == Z_STREAM_END else { throw FileOpError.io }
        return output
    }
}

private extension Data {
    mutating func append(u16 value: UInt16) {
        var v = value.littleEndian
        Swift.withUnsafeBytes(of: &v) { append(contentsOf: $0) }
    }

    mutating func append(u32 value: UInt32) {
        var v = value.littleEndian
        Swift.withUnsafeBytes(of: &v) { append(contentsOf: $0) }
    }

    func u16(_ offset: Int) -> UInt16 {
        UInt16(self[offset]) | (UInt16(self[offset + 1]) << 8)
    }

    func u32(_ offset: Int) -> UInt32 {
        UInt32(self[offset]) | (UInt32(self[offset + 1]) << 8) | (UInt32(self[offset + 2]) << 16) | (UInt32(self[offset + 3]) << 24)
    }
}
