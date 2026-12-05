package rapira.interfeys;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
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
    private static final String BOM = "\uFEFF";

    private final Path put;
    private final Path realnyyPut;
    private final byte[] kontrolnayaSumma;
    private final boolean estBom;
    private final String perevodStroki;

    private IshodnyyFayl(Path put, Path realnyyPut, byte[] kontrolnayaSumma, boolean estBom, String perevodStroki) {
        this.put = put;
        this.realnyyPut = realnyyPut;
        this.kontrolnayaSumma = kontrolnayaSumma;
        this.estBom = estBom;
        this.perevodStroki = perevodStroki;
    }

    record Prochitannyy(String kod, IshodnyyFayl fayl) {
    }

    static Prochitannyy otkryt(Path put) throws IOException {
        Path realnyyPut = put.toRealPath();
        byte[] dannye = Files.readAllBytes(realnyyPut);
        String kod = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(dannye)).toString();
        boolean estBom = kod.startsWith(BOM);
        String soderzhimoe = estBom ? kod.substring(BOM.length()) : kod;
        return new Prochitannyy(soderzhimoe, new IshodnyyFayl(put, realnyyPut, sha256().digest(dannye),
                estBom, naytiPerevodStroki(soderzhimoe)));
    }

    IshodnyyFayl sohranit(String kod) throws IOException {
        String tekst = (estBom ? BOM : "") + kod.replace("\n", perevodStroki);
        ByteBuffer utf8 = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(tekst));
        byte[] dannye = new byte[utf8.remaining()];
        utf8.get(dannye);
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
            return new IshodnyyFayl(put, realnyyPut, sha256().digest(dannye), estBom, perevodStroki);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(vremennyy);
            } catch (IOException oshibkaOchistki) {
                e.addSuppressed(oshibkaOchistki);
            }
            throw e;
        }
    }

    private static String naytiPerevodStroki(String kod) {
        for (int i = 0; i < kod.length(); i++) {
            char znak = kod.charAt(i);
            if (znak == '\r') {
                return i + 1 < kod.length() && kod.charAt(i + 1) == '\n' ? "\r\n" : "\r";
            }
            if (znak == '\n') {
                break;
            }
        }
        return "\n";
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
