import XCTest
@testable import LlanioFiles

final class FileOpsTests: XCTestCase {
    var root: URL!
    var store: FileStore!

    override func setUpWithError() throws {
        root = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString, isDirectory: true)
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        store = FileStore(documents: root)
    }

    override func tearDownWithError() throws {
        try? FileManager.default.removeItem(at: root)
    }

    func testCreateRenameAndList() throws {
        try store.createFolder(in: root, name: "Inbox")
        let folder = store.makeItem(root.appendingPathComponent("Inbox"))
        try store.rename(folder, to: "Archive")
        let names = store.list(root, sort: SortOrder(), showHidden: false)?.map(\.name) ?? []
        XCTAssertTrue(names.contains("Archive"))
        XCTAssertFalse(names.contains("Inbox"))
    }

    func testTrashAndRestore() throws {
        let file = root.appendingPathComponent("note.txt")
        try "hello".write(to: file, atomically: true, encoding: .utf8)
        let item = store.makeItem(file)
        let entries = try store.trash([item])
        XCTAssertEqual(entries.count, 1)
        XCTAssertFalse(FileManager.default.fileExists(atPath: file.path))
        try store.restore(entries[0])
        XCTAssertTrue(FileManager.default.fileExists(atPath: file.path))
    }

    func testZipRoundTrip() throws {
        let file = root.appendingPathComponent("hello.txt")
        try "zip-me".write(to: file, atomically: true, encoding: .utf8)
        let zip = root.appendingPathComponent("hello.zip")
        try ZipOps.compress(items: [file], to: zip)
        try FileManager.default.removeItem(at: file)
        try ZipOps.extract(zip: zip, to: root)
        let restored = try String(contentsOf: file, encoding: .utf8)
        XCTAssertEqual(restored, "zip-me")
    }

    func testDuplicateDetection() throws {
        try "same".write(to: root.appendingPathComponent("a.txt"), atomically: true, encoding: .utf8)
        try "same".write(to: root.appendingPathComponent("b.txt"), atomically: true, encoding: .utf8)
        let result = store.analyze(roots: [root])
        let dups = result[.duplicates] ?? []
        XCTAssertGreaterThanOrEqual(dups.count, 2)
        XCTAssertEqual(dups.filter(\.kept).count, 1)
    }
}
