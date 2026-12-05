package rapira.lexika;

public enum VidLeksemy {
    IDENTIFIKATOR("id"), KONSTANTA("lit"),
    IMENA("ИМЕНА"), VYBOR("ВЫБОР"), IZ("ИЗ"), INACHE("ИНАЧЕ"), VSE("ВСЕ"), KNC("КНЦ"),
    PLUS("+"), MINUS("-"), UMNOZHENIE("*"), DELENIE("/"), STEPEN("**"), STRELKA("->"),
    ZAPYATAYA(","), TOCHKA_S_ZAPYATOY(";"), DVOETOCHIE(":"),
    LEVAYA_SKOBKA("("), PRAVAYA_SKOBKA(")"),
    KONEC_VVODA("конец ввода");

    private final String terminal;

    VidLeksemy(String terminal) {
        this.terminal = terminal;
    }

    public String terminal() {
        return terminal;
    }
}
