import Foundation
import CryptoKit
import CommonCrypto

/// A portal from the Android backup: address and MAC.
struct Portal: Codable, Hashable, Identifiable {
    var address: String
    var mac: String
    var enabled: Bool = true
    var id: String { "\(address)|\(mac)" }

    /// Host (and port) for display, like Android's source label.
    var label: String {
        guard let url = URL(string: address), let host = url.host else { return address }
        return url.port.map { "\(host):\($0)" } ?? host
    }
}

enum BackupError: LocalizedError {
    case notABackup, passwordMissing, passwordWrong, damaged, noPortals

    var errorDescription: String? {
        switch self {
        case .notABackup: return "Das ist keine StreamWatch-Sicherung."
        case .passwordMissing: return "Diese Sicherung ist mit einem Passwort geschützt."
        case .passwordWrong: return "Das Passwort ist falsch."
        case .damaged: return "Die Sicherung ist beschädigt."
        case .noPortals: return "In der Sicherung sind keine Portale."
        }
    }
}

/// Reads backups of the Android app (BackupCodec.kt): "SWB1" with the fixed app key, "SWB2" with a
/// password (PBKDF2-HMAC-SHA256, rounds in the file). The content is gzip-compressed JSON.
enum BackupReader {
    private static let plainMagic = Data("SWB1".utf8)
    private static let protectedMagic = Data("SWB2".utf8)
    private static let nonceBytes = 12
    private static let saltBytes = 16

    static func isProtected(_ data: Data) -> Bool {
        data.count > protectedMagic.count + saltBytes + 4 + nonceBytes && data.prefix(4) == protectedMagic
    }

    /// The portals of a backup file; [password] is needed for protected files.
    static func portals(from data: Data, password: String?) throws -> [Portal] {
        let json = try decode(data, password: password)
        guard let root = try JSONSerialization.jsonObject(with: json) as? [String: Any],
              root["format"] as? String == "streamwatch-backup",
              let parts = root["parts"] as? [String: Any] else { throw BackupError.notABackup }
        guard let portals = (parts["PORTALS"] as? [String: Any])?["portals"] as? [[String: Any]] else {
            throw BackupError.noPortals
        }
        let result = portals.compactMap { entry -> Portal? in
            guard let address = (entry["address"] as? String)?.trimmingCharacters(in: .whitespaces),
                  let mac = entry["mac"] as? String, address.hasPrefix("http") else { return nil }
            return Portal(address: address, mac: mac, enabled: entry["enabled"] as? Bool ?? true)
        }
        if result.isEmpty { throw BackupError.noPortals }
        return result
    }

    private static func decode(_ data: Data, password: String?) throws -> Data {
        let bytes = [UInt8](data)
        if isProtected(data) {
            guard let password, !password.isEmpty else { throw BackupError.passwordMissing }
            var at = protectedMagic.count
            let salt = Data(bytes[at..<at + saltBytes]); at += saltBytes
            let rounds = bytes[at..<at + 4].reduce(0) { ($0 << 8) | Int($1) }; at += 4
            guard (10_000...10_000_000).contains(rounds) else { throw BackupError.damaged }
            let nonce = Data(bytes[at..<at + nonceBytes]); at += nonceBytes
            let header = Data(bytes[0..<at])
            let key = try pbkdf2(password: password, salt: salt, rounds: rounds)
            do {
                return try gunzip(open(Data(bytes[at...]), key: key, nonce: nonce, header: header))
            } catch is CryptoKitError {
                throw BackupError.passwordWrong
            }
        }
        guard data.count > plainMagic.count + nonceBytes, data.prefix(4) == plainMagic else { throw BackupError.notABackup }
        let key = SymmetricKey(data: SHA256.hash(data: Data("StreamWatch backup v1 · 7f3c9a1e-5b42-4d8e-a6f0-2c9e81d4b7a5".utf8)))
        let nonce = Data(bytes[plainMagic.count..<plainMagic.count + nonceBytes])
        do {
            return try gunzip(open(Data(bytes[(plainMagic.count + nonceBytes)...]), key: key, nonce: nonce, header: plainMagic))
        } catch is CryptoKitError {
            throw BackupError.damaged
        }
    }

    /// AES-GCM as Java writes it: ciphertext followed by the 16-byte tag, header as associated data.
    private static func open(_ sealed: Data, key: SymmetricKey, nonce: Data, header: Data) throws -> Data {
        guard sealed.count > 16 else { throw BackupError.damaged }
        let box = try AES.GCM.SealedBox(nonce: AES.GCM.Nonce(data: nonce),
                                        ciphertext: sealed.dropLast(16), tag: sealed.suffix(16))
        return try AES.GCM.open(box, using: key, authenticating: header)
    }

    private static func pbkdf2(password: String, salt: Data, rounds: Int) throws -> SymmetricKey {
        var key = [UInt8](repeating: 0, count: 32)
        let passwordBytes = Array(password.utf8)
        let status = salt.withUnsafeBytes { saltBuffer in
            CCKeyDerivationPBKDF(CCPBKDFAlgorithm(kCCPBKDF2),
                                 passwordBytes.map { Int8(bitPattern: $0) }, passwordBytes.count,
                                 saltBuffer.bindMemory(to: UInt8.self).baseAddress, salt.count,
                                 CCPseudoRandomAlgorithm(kCCPRFHmacAlgSHA256), UInt32(rounds), &key, key.count)
        }
        guard status == kCCSuccess else { throw BackupError.damaged }
        return SymmetricKey(data: key)
    }

    /// gzip → raw DEFLATE (header and trailer removed), then Apple's zlib (= raw DEFLATE) decoder.
    private static func gunzip(_ data: Data) throws -> Data {
        let bytes = [UInt8](data)
        guard bytes.count > 18, bytes[0] == 0x1f, bytes[1] == 0x8b, bytes[2] == 8 else { throw BackupError.damaged }
        let flags = bytes[3]
        var at = 10
        if flags & 0x04 != 0 { at += 2 + Int(bytes[at]) | Int(bytes[at + 1]) << 8 }
        if flags & 0x08 != 0 { while at < bytes.count && bytes[at] != 0 { at += 1 }; at += 1 }
        if flags & 0x10 != 0 { while at < bytes.count && bytes[at] != 0 { at += 1 }; at += 1 }
        if flags & 0x02 != 0 { at += 2 }
        guard at < bytes.count - 8 else { throw BackupError.damaged }
        let deflated = Data(bytes[at..<(bytes.count - 8)]) as NSData
        return try deflated.decompressed(using: .zlib) as Data
    }
}
