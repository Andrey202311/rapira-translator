package rapira.interfeys;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

final class IshodnyyFayl {
    private final Path put;
    private final Path realnyyPut;
    private final byte[] kontrolnayaSumma;

    private IshodnyyFayl(Path put, Path realnyyPut, byte[] kontrolnayaSumma) {
        this.put = put;
        this.realnyyPut = realnyyPut;
        this.kontrolnayaSumma = kontrolnayaSumma;
    }

    record Prochitannyy(String kod, IshodnyyFayl fayl) {
    }

    static Prochitannyy otkryt(Path put) throws IOException {
        Path realnyyPut = put.toRealPath();
        byte[] dannye = Files.readAllBytes(realnyyPut);
        String kod = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(dannye)).toString();
        if (kod.startsWith("\uFEFF")) {
            kod = kod.substring(1);
        }
        return new Prochitannyy(kod, new IshodnyyFayl(put, realnyyPut, sha256().digest(dannye)));
    }

    IshodnyyFayl sohranit(String kod) throws IOException {
        byte[] dannye = kod.getBytes(StandardCharsets.UTF_8);
        Path vremennyy = Files.createTempFile(realnyyPut.getParent(), ".rapira-", ".tmp");
        try {
            Files.write(vremennyy, dannye);
            proveritVersiyu();
            try {
                Files.move(vremennyy, realnyyPut, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                proveritVersiyu();
                Files.move(vremennyy, realnyyPut, StandardCopyOption.REPLACE_EXISTING);
            }
            return new IshodnyyFayl(put, realnyyPut, sha256().digest(dannye));
        } finally {
            Files.deleteIfExists(vremennyy);
        }
    }

    private void proveritVersiyu() throws IOException {
        if (!realnyyPut.equals(put.toRealPath()) || !Arrays.equals(kontrolnayaSumma, summaNaDiske())) {
            throw new IOException("Файл изменился на диске после открытия. Ваши правки остались в редакторе.");
        }
    }

    private byte[] summaNaDiske() throws IOException {
        MessageDigest sha256 = sha256();
        try (var vhod = new DigestInputStream(Files.newInputStream(realnyyPut), sha256)) {
            vhod.transferTo(OutputStream.nullOutputStream());
        }
        return sha256.digest();
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Отсутствует SHA-256", e);
        }
    }

    Path put() {
        return put;
    }
}
