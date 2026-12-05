package rapira.lexika;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class ProsmotrLeksem {
    public static void main(String[] argumenty) {
        if (argumenty.length == 0) {
            ZapuskRapiry.main(argumenty);
            return;
        }

        PrintWriter vyvod = new PrintWriter(new BufferedWriter(new OutputStreamWriter(System.out, StandardCharsets.UTF_8)));
        PrintWriter oshibki = new PrintWriter(System.err, true, StandardCharsets.UTF_8);

        if (argumenty.length > 1) {
            oshibki.println("Укажите один путь к файлу программы на Рапире (UTF-8).");
            System.exit(2);
        }

        try {
            PotokLeksem potok = PotokLeksem.izFayla(Path.of(argumenty[0]));
            vyvod.println("Строка\tСтолбец\tТерминал\tЛексема");
            Leksema leksema;
            do {
                leksema = potok.sleduyushchaya();
                vyvod.println(leksema.stroka() + "\t" + leksema.stolbec() + "\t"
                        + leksema.vid().terminal() + "\t" + leksema.tekst());
            } while (leksema.vid() != VidLeksemy.KONEC_VVODA);
        } catch (OshibkaLeksiki e) {
            vyvod.flush();
            oshibki.println(e.getMessage());
            System.exit(1);
        } catch (IOException | InvalidPathException e) {
            oshibki.println("Ошибка чтения файла: " + e.getMessage());
            System.exit(2);
        }
        vyvod.flush();
    }
}
