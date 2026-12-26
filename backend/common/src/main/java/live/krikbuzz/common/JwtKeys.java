package live.krikbuzz.common;

import com.nimbusds.jose.jwk.RSAKey;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/** Shared RS256 key construction for auth signing and resource-service verification. */
public final class JwtKeys {
    private JwtKeys() {}

    public static RSAKey from(KeyPair pair) {
        return new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .privateKey((RSAPrivateKey) pair.getPrivate()).keyID("krikbuzz-auth").build();
    }

    public static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create RSA signing key", e);
        }
    }

    public static KeyPair load(String base64PrivateKey) {
        if (base64PrivateKey.isBlank()) return generate();
        try {
            var factory = java.security.KeyFactory.getInstance("RSA");
            var spec = new java.security.spec.PKCS8EncodedKeySpec(java.util.Base64.getDecoder().decode(base64PrivateKey.strip()));
            var privateKey = (java.security.interfaces.RSAPrivateCrtKey) factory.generatePrivate(spec);
            var publicKey = factory.generatePublic(new java.security.spec.RSAPublicKeySpec(
                    privateKey.getModulus(), privateKey.getPublicExponent()));
            return new KeyPair(publicKey, privateKey);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid JWT_PRIVATE_KEY", e);
        }
    }
}
