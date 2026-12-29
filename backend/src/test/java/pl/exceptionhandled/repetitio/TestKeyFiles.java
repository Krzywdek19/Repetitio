package pl.exceptionhandled.repetitio;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

final class TestKeyFiles {
    static final Path PRIVATE_KEY;
    static final Path PUBLIC_KEY;

    static {
        try {
            var generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            var pair = generator.generateKeyPair();
            Path directory = Files.createTempDirectory("repetitio-test-keys-");
            directory.toFile().deleteOnExit();
            PRIVATE_KEY = write(directory.resolve("private.pem"), "PRIVATE KEY", pair.getPrivate().getEncoded());
            PUBLIC_KEY = write(directory.resolve("public.pem"), "PUBLIC KEY", pair.getPublic().getEncoded());
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    private static Path write(Path path, String label, byte[] encoded) throws java.io.IOException {
        Files.writeString(path, "-----BEGIN " + label + "-----\n"
                + Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(encoded)
                + "\n-----END " + label + "-----\n");
        path.toFile().deleteOnExit();
        return path;
    }
}
