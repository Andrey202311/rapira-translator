package rapira.lexika;

/** Позиции начинаются с единицы. Текст сохраняет исходный регистр. */
public record Leksema(VidLeksemy vid, String tekst, int stroka, int stolbec) {
}
