import CryptoKit
import Foundation
import Shared

final class CryptoKitAesGcm: NSObject, AesGcm {
    private static let tagSize = 16

    func seal(key: Data, nonce: Data, plaintext: Data, associatedData: Data) -> Data? {
        guard let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.seal(
                  plaintext, using: SymmetricKey(data: key), nonce: nonce, authenticating: associatedData
              )
        else { return nil }
        return box.ciphertext + box.tag
    }

    func open(key: Data, nonce: Data, ciphertext: Data, associatedData: Data) -> Data? {
        guard ciphertext.count >= Self.tagSize,
              let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.SealedBox(
                  nonce: nonce, ciphertext: ciphertext.dropLast(Self.tagSize), tag: ciphertext.suffix(Self.tagSize)
              )
        else { return nil }
        return try? AES.GCM.open(box, using: SymmetricKey(data: key), authenticating: associatedData)
    }
}
