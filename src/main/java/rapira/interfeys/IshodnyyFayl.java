package rapira.interfeys;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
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
    private final boolean gotovyyPrimer;

    private IshodnyyFayl(Path put, Path realnyyPut, byte[] kontrolnayaSumma, boolean estBom,
                        String perevodStroki, boolean gotovyyPrimer) {
        this.put = put;
        this.realnyyPut = realnyyPut;
        this.kontrolnayaSumma = kontrolnayaSumma;
        this.estBom = estBom;
        this.perevodStroki = perevodStroki;
        this.gotovyyPrimer = gotovyyPrimer;
    }

    record Prochitannyy(String kod, IshodnyyFayl fayl) {
    }

    static final class KonfliktVersiy extends IOException {
        KonfliktVersiy(String soobshchenie) {
            super(soobshchenie);
        }

        KonfliktVersiy(String soobshchenie, IOException prichina) {
            super(soobshchenie, prichina);
        }
    }

    static Prochitannyy otkryt(Path put) throws IOException {
        put = put.toAbsolutePath().normalize();
        Path realnyyPut = put.toRealPath();
        byte[] dannye = Files.readAllBytes(realnyyPut);
        String kod = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(dannye)).toString();
        boolean estBom = kod.startsWith(BOM);
        String soderzhimoe = estBom ? kod.substring(BOM.length()) : kod;
        return new Prochitannyy(soderzhimoe, new IshodnyyFayl(put, realnyyPut, sha256().digest(dannye),
                estBom, naytiPerevodStroki(soderzhimoe), SpisokPrimerov.zashchishchennyyPut(put, realnyyPut)));
    }

    IshodnyyFayl sohranit(String kod) throws IOException {
        if (gotovyyPrimer) {
            throw new IOException("Изменения готового примера можно сохранить только в копию.");
        }
        try {
            return zapisat(kod, put, realnyyPut, false);
        } catch (NoSuchFileException e) {
            throw new KonfliktVersiy("Исходный файл или его папка больше недоступны. Ваши правки остались в редакторе.", e);
        }
    }

    IshodnyyFayl sohranitKopiyu(Path novyyPut, String kod) throws IOException {
        Path putKopii = novyyPut.toAbsolutePath().normalize();
        Path realnyyPutKopii = putKopii.getParent().toRealPath().resolve(putKopii.getFileName());
        if (SpisokPrimerov.zashchishchennyyPut(putKopii, realnyyPutKopii)) {
            throw new IOException("Выберите папку вне каталога готовых примеров.");
        }
        try {
            return zapisat(kod, putKopii, realnyyPutKopii, true);
        } catch (FileAlreadyExistsException e) {
            throw new IOException("Файл с таким именем уже существует. Выберите другое имя.", e);
        }
    }

    private IshodnyyFayl zapisat(String kod, Path putFayla, Path realnyyPutFayla, boolean kopiya)
            throws IOException {
        String tekst = (estBom ? BOM : "") + kod.replace("\n", perevodStroki);
        ByteBuffer utf8 = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(tekst));
        byte[] dannye = new byte[utf8.remaining()];
        utf8.get(dannye);
        // Готовим данные рядом с назначением, чтобы ошибка записи не повредила исходник.
        Path vremennyy = Files.createTempFile(realnyyPutFayla.getParent(), ".rapira-", ".tmp");
        try {
            Files.write(vremennyy, dannye);
            if (kopiya) {
                Files.move(vremennyy, realnyyPutFayla);
            } else {
                zamenitFayl(vremennyy);
            }
            return new IshodnyyFayl(putFayla, realnyyPutFayla, sha256().digest(dannye), estBom, perevodStroki, false);
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(vremennyy);
            } catch (IOException oshibkaOchistki) {
                e.addSuppressed(oshibkaOchistki);
            }
            throw e;
        }
    }

    private void zamenitFayl(Path vremennyy) throws IOException {
        proveritVersiyu();
        try {
            Files.move(vremennyy, realnyyPut, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            proveritVersiyu();
            Files.move(vremennyy, realnyyPut, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    boolean gotovyyPrimer() {
        return gotovyyPrimer;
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
        try {
            if (!realnyyPut.equals(put.toRealPath()) || !Arrays.equals(kontrolnayaSumma, summaNaDiske())) {
                throw new KonfliktVersiy("Файл изменился на диске после открытия. Ваши правки остались в редакторе.");
            }
        } catch (NoSuchFileException e) {
            throw new KonfliktVersiy("Исходный файл больше недоступен по прежнему пути. Ваши правки остались в редакторе.", e);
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
