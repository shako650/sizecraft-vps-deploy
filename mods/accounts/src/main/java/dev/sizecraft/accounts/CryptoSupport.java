package dev.sizecraft.accounts;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
public final class CryptoSupport {
    private static final SecureRandom RANDOM = new SecureRandom();
    private CryptoSupport() {}
    public static byte[] randomBytes(int length) { byte[] bytes = new byte[length]; RANDOM.nextBytes(bytes); return bytes; }
    public static String token(int bytes) { return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(bytes)); }
    public static byte[] derivePassword(String password, byte[] salt, int iterations) { try { PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 512); return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); } catch (Exception error) { throw new IllegalStateException("PBKDF2 unavailable", error); } }
    public static byte[] hmac(byte[] key, byte[] data) { try { Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(key, "HmacSHA256")); return mac.doFinal(data); } catch (Exception error) { throw new IllegalStateException("HMAC unavailable", error); } }
    public static String hmacText(String key, String data) { return Base64.getEncoder().encodeToString(hmac(key.getBytes(StandardCharsets.UTF_8), data.getBytes(StandardCharsets.UTF_8))); }
    public static String sha256Hex(byte[] data) { try { return hex(MessageDigest.getInstance("SHA-256").digest(data)); } catch (Exception error) { throw new IllegalStateException(error); } }
    public static String hex(byte[] bytes) { StringBuilder result = new StringBuilder(bytes.length * 2); for (byte value : bytes) result.append(String.format("%02x", value & 0xff)); return result.toString(); }
    public static boolean equal(String first, String second) { return first != null && second != null && MessageDigest.isEqual(first.getBytes(StandardCharsets.UTF_8), second.getBytes(StandardCharsets.UTF_8)); }
    public static String sessionSignature(String secret, String method, String path, long timestamp, String nonce, byte[] body) { return hmacText(secret, method + "\n" + path + "\n" + timestamp + "\n" + nonce + "\n" + sha256Hex(body)); }
    public static KeyPair generateRsaKeyPair() { try { KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048, RANDOM); return generator.generateKeyPair(); } catch (Exception error) { throw new IllegalStateException(error); } }
    public static String publicKeyBase64(PublicKey publicKey) { return Base64.getEncoder().encodeToString(publicKey.getEncoded()); }
    public static byte[] decryptBytes(PrivateKey privateKey, String ciphertextBase64) { try { Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding"); cipher.init(Cipher.DECRYPT_MODE, privateKey, new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT)); return cipher.doFinal(Base64.getDecoder().decode(ciphertextBase64)); } catch (Exception error) { throw new IllegalArgumentException("Invalid RSA ciphertext", error); } }
}
