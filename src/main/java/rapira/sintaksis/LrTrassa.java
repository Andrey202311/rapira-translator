package rapira.sintaksis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import rapira.sintaksis.LrRazbor.Shag;

public final class LrTrassa implements Consumer<Shag> {
    private static final int LIMIT = 20_000;
    private final List<Shag> shagi = new ArrayList<>();
    private long vsego;

    @Override
    public void accept(Shag shag) {
        vsego++;
        if (shagi.size() < LIMIT) {
            shagi.add(shag);
        } else {
            // Сохраняем первые шаги и итоговое действие даже при длинном разборе.
            shagi.set(LIMIT - 1, shag);
        }
    }

    public List<Shag> shagi() {
        return Collections.unmodifiableList(shagi);
    }

    public String zagolovok() {
        if (vsego <= LIMIT) {
            return "Ход LR-разбора";
        }
        return "Ход LR-разбора · первые " + (LIMIT - 1) + " и последний шаг · пропущено: " + (vsego - LIMIT);
    }
}
