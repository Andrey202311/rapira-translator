package rapira.lexika;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import static rapira.lexika.VidLeksemy.*;

public final class PotokLeksem {
    private static final int DLINA_IMENI = 6;
    private static final int MAX_KONSTANTA = 255;

    private final String tekst;
    private final int granica;
    private int poziciya;
    private int stroka = 1;
    private int nachaloStroki;

    public PotokLeksem(String tekst) {
        this.tekst = Objects.requireNonNull(tekst);
        granica = tekst.length();
    }

    public static PotokLeksem izFayla(Path put) throws IOException {
        return new PotokLeksem(prochitatFayl(put));
    }

    static String prochitatFayl(Path put) throws IOException {
        String tekst = Files.readString(put, StandardCharsets.UTF_8);
        return tekst.startsWith("\uFEFF") ? tekst.substring(1) : tekst;
    }

    /**
     * Читает очередную лексему, пропуская пробельные символы.
     *
     * @return лексема с координатами или признак конца ввода
     * @throws OshibkaLeksiki если входной фрагмент нельзя распознать
     */
    public Leksema sleduyushchaya() throws OshibkaLeksiki {
        propustitProbely();
        int nachalo = poziciya;
        int stolbec = nachalo - nachaloStroki + 1;

        if (nachalo == granica) {
            return new Leksema(KONEC_VVODA, "", stroka, stolbec);
        }

        char znak = tekst.charAt(nachalo);
        VidLeksemy vid;
        if (bukva(znak)) {
            vid = prochitatSlovo(nachalo, stolbec);
        } else if (cifra(znak)) {
            prochitatKonstantu(nachalo, stolbec);
            vid = KONSTANTA;
        } else {
            vid = prochitatZnak(znak, stolbec);
            return new Leksema(vid, vid.terminal(), stroka, stolbec);
        }
        return new Leksema(vid, tekst.substring(nachalo, poziciya), stroka, stolbec);
    }

    private void propustitProbely() {
        while (poziciya < granica) {
            switch (tekst.charAt(poziciya)) {
                case ' ', '\t' -> poziciya++;
                case '\r', '\n' -> {
                    // CRLF занимает две позиции в тексте, но переводит на одну строку.
                    if (tekst.charAt(poziciya++) == '\r' && sleduyushchiyZnak('\n')) {
                        poziciya++;
                    }
                    stroka++;
                    nachaloStroki = poziciya;
                }
                default -> {
                    return;
                }
            }
        }
    }

    private VidLeksemy prochitatSlovo(int nachalo, int stolbec) throws OshibkaLeksiki {
        int konec = nachalo + 1;
        while (konec < granica) {
            char znak = tekst.charAt(konec);
            if (!bukva(znak) && !cifra(znak)) {
                break;
            }
            if (konec - nachalo == DLINA_IMENI) {
                throw new OshibkaLeksiki(stroka, stolbec, "имя длиннее шести символов");
            }
            konec++;
        }
        poziciya = konec;

        // Сравниваем слово целиком и сохраняем его исходное написание.
        return switch (konec - nachalo) {
            case 2 -> slovo(nachalo, IZ) ? IZ : IDENTIFIKATOR;
            case 3 -> {
                if (slovo(nachalo, VSE)) yield VSE;
                if (slovo(nachalo, KNC)) yield KNC;
                yield IDENTIFIKATOR;
            }
            case 5 -> {
                if (slovo(nachalo, IMENA)) yield IMENA;
                if (slovo(nachalo, VYBOR)) yield VYBOR;
                if (slovo(nachalo, INACHE)) yield INACHE;
                yield IDENTIFIKATOR;
            }
            default -> IDENTIFIKATOR;
        };
    }

    private boolean slovo(int nachalo, VidLeksemy vid) {
        String klyuch = vid.terminal();
        return tekst.regionMatches(true, nachalo, klyuch, 0, klyuch.length());
    }

    private void prochitatKonstantu(int nachalo, int stolbec) throws OshibkaLeksiki {
        int konec = nachalo;
        int chislo = 0;
        while (konec < granica) {
            char znak = tekst.charAt(konec);
            if (!cifra(znak)) {
                break;
            }
            chislo = chislo * 10 + (znak - '0');
            if (chislo > MAX_KONSTANTA) {
                throw new OshibkaLeksiki(stroka, stolbec, "константа вне диапазона 0–255");
            }
            konec++;
        }
        poziciya = konec;
    }

    private VidLeksemy prochitatZnak(char znak, int stolbec) throws OshibkaLeksiki {
        VidLeksemy vid = switch (znak) {
            case '+' -> PLUS;
            case '-' -> sostavnoyZnak('>') ? STRELKA : MINUS;
            case '*' -> sostavnoyZnak('*') ? STEPEN : UMNOZHENIE;
            case '/' -> DELENIE;
            case ',' -> ZAPYATAYA;
            case ';' -> TOCHKA_S_ZAPYATOY;
            case ':' -> DVOETOCHIE;
            case '(' -> LEVAYA_SKOBKA;
            case ')' -> PRAVAYA_SKOBKA;
            case '>' -> throw new OshibkaLeksiki(stroka, stolbec, "знак «>» допустим только в «->»");
            default -> {
                int kod = tekst.codePointAt(poziciya);
                String unicode = "U+%04X".formatted(kod);
                String znakVSoobshchenii = Character.isISOControl(kod) || Character.isSpaceChar(kod)
                        || Character.getType(kod) == Character.FORMAT
                        ? unicode : "«" + Character.toString(kod) + "» (" + unicode + ")";
                throw new OshibkaLeksiki(stroka, stolbec, "недопустимый символ " + znakVSoobshchenii);
            }
        };
        poziciya++;
        return vid;
    }

    private boolean sostavnoyZnak(char znak) {
        int vtoroy = poziciya + 1;
        if (vtoroy < granica && tekst.charAt(vtoroy) == znak) {
            poziciya = vtoroy;
            return true;
        }
        return false;
    }

    private boolean sleduyushchiyZnak(char znak) {
        return poziciya < granica && tekst.charAt(poziciya) == znak;
    }

    private static boolean cifra(char znak) {
        return znak >= '0' && znak <= '9';
    }

    private static boolean bukva(char znak) {
        return (znak >= 'A' && znak <= 'Z') || (znak >= 'a' && znak <= 'z')
                || (znak >= 'А' && znak <= 'я') || znak == 'Ё' || znak == 'ё';
    }
}
