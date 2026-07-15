// All of this runs in the browser. The server never sees vault passphrases,
// plaintext TOTP secrets, or generated codes - only AES ciphertext.

const VAULT_VERIFIER_PLAINTEXT = "GATEKEEP_VERIFY_V1";

/** AES-encrypt (CryptoJS) a plaintext string with the vault passphrase. */
function vaultEncrypt(plaintext, passphrase) {
  return CryptoJS.AES.encrypt(plaintext, passphrase).toString();
}

/** AES-decrypt a ciphertext string with the vault passphrase. Returns null on failure. */
function vaultDecrypt(ciphertext, passphrase) {
  try {
    const bytes = CryptoJS.AES.decrypt(ciphertext, passphrase);
    const text = bytes.toString(CryptoJS.enc.Utf8);
    return text.length > 0 ? text : null;
  } catch (e) {
    return null;
  }
}

/** Decodes a base32 (RFC 4648) TOTP secret into a Uint8Array. */
function base32Decode(input) {
  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  const clean = input.toUpperCase().replace(/=+$/, "").replace(/\s+/g, "");
  let bits = "";
  for (const char of clean) {
    const idx = alphabet.indexOf(char);
    if (idx === -1) continue;
    bits += idx.toString(2).padStart(5, "0");
  }
  const bytes = [];
  for (let i = 0; i + 8 <= bits.length; i += 8) {
    bytes.push(parseInt(bits.substring(i, i + 8), 2));
  }
  return new Uint8Array(bytes);
}

/** Computes the current 6-digit TOTP code (30s period, RFC 6238) for a base32 secret. */
async function generateTotpCode(base32Secret, forTimeMs) {
  const keyBytes = base32Decode(base32Secret);
  const period = 30;
  const counter = Math.floor((forTimeMs ?? Date.now()) / 1000 / period);

  const counterBytes = new ArrayBuffer(8);
  const counterView = new DataView(counterBytes);
  // Split into two 32-bit halves since DataView has no native 64-bit int write.
  counterView.setUint32(0, Math.floor(counter / 2 ** 32));
  counterView.setUint32(4, counter % 2 ** 32);

  const cryptoKey = await window.crypto.subtle.importKey(
    "raw",
    keyBytes,
    { name: "HMAC", hash: "SHA-1" },
    false,
    ["sign"]
  );
  const signature = await window.crypto.subtle.sign("HMAC", cryptoKey, counterBytes);
  const digest = new Uint8Array(signature);

  const offset = digest[digest.length - 1] & 0x0f;
  const binary =
    ((digest[offset] & 0x7f) << 24) |
    ((digest[offset + 1] & 0xff) << 16) |
    ((digest[offset + 2] & 0xff) << 8) |
    (digest[offset + 3] & 0xff);

  const otp = (binary % 1000000).toString().padStart(6, "0");
  const secondsRemaining = period - (Math.floor((forTimeMs ?? Date.now()) / 1000) % period);
  return { code: otp, secondsRemaining };
}
