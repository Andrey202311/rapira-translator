package rapira.lexika;

public final class OshibkaLeksiki extends Exception {
    private static final long serialVersionUID = 1L;

    private final int stroka;
    private final int stolbec;
    private final String prichina;

    OshibkaLeksiki(int stroka, int stolbec, String prichina) {
        super("Лексическая ошибка, строка " + stroka + ", столбец " + stolbec + ": " + prichina);
        this.stroka = stroka;
        this.stolbec = stolbec;
        this.prichina = prichina;
    }

    public int stroka() {
        return stroka;
    }

    public int stolbec() {
        return stolbec;
    }

    public String prichina() {
        return prichina;
    }
}
