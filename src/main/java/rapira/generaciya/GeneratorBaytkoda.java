package rapira.generaciya;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import rapira.lexika.Leksema;
import rapira.sintaksis.Derevo;

import static org.objectweb.asm.Opcodes.*;

final class GeneratorBaytkoda {
    static final String CLASS_NAME = "RapiraGenerated";

    private final Map<String, Integer> slots = new LinkedHashMap<>();
    private MethodVisitor method;
    private boolean usesPower;
    private int poslednyayaStroka;

    byte[] sformirovat(Derevo.Programma programma, String imyaIshodnika) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        writer.visit(V17, ACC_PUBLIC | ACC_FINAL | ACC_SUPER, CLASS_NAME, null, "java/lang/Object", null);
        writer.visitSource(imyaIshodnika, null);
        method = writer.visitMethod(ACC_PUBLIC | ACC_STATIC, "main", "([Ljava/lang/String;)V", null, null);
        method.visitCode();

        Label start = new Label();
        Label end = new Label();
        Label entry = new Label();
        method.visitLabel(entry);
        for (var declaration : programma.obyavleniya()) {
            for (Leksema name : declaration.imena()) {
                // Слот 0 уже занят параметром String[] args.
                int index = slots.size() + 1;
                slots.put(key(name), index);
                otmetitStroku(name);
                pushInt(0);
                method.visitVarInsn(ISTORE, index);
            }
        }

        method.visitLabel(start);
        var vetvi = new ArrayDeque<Runnable>();
        for (Derevo.Operator operator : programma.operatory()) {
            zapisatOperator(operator, vetvi);
            while (!vetvi.isEmpty()) {
                vetvi.pop().run();
            }
        }
        slots.forEach(this::printValue);
        method.visitInsn(RETURN);
        method.visitLabel(end);

        method.visitLocalVariable("args", "[Ljava/lang/String;", null, entry, end, 0);
        slots.forEach((name, index) -> method.visitLocalVariable(name, "I", null, start, end, index));
        method.visitMaxs(0, 0);
        method.visitEnd();
        if (usesPower) {
            emitPowerMethod(writer);
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private void zapisatOperator(Derevo.Operator operator, ArrayDeque<Runnable> ochered) {
        if (operator instanceof Derevo.Prisvaivanie prisvaivanie) {
            zapisatVyrazhenie(prisvaivanie.vyrazhenie());
            otmetitStroku(prisvaivanie.poluchatel());
            method.visitVarInsn(ISTORE, slots.get(key(prisvaivanie.poluchatel())));
        } else if (operator instanceof Derevo.Vybor vybor) {
            zapisatVybor(vybor, ochered);
        }
    }

    private void zapisatVybor(Derevo.Vybor vybor, ArrayDeque<Runnable> ochered) {
        Label konec = new Label();
        Label inache = vybor.inache() == null ? konec : new Label();
        Map<Integer, Label> metki = new TreeMap<>();
        Label[] vetvi = new Label[vybor.varianty().size()];
        for (int i = 0; i < vetvi.length; i++) {
            Label nachalo = new Label();
            vetvi[i] = nachalo;
            for (Derevo.Konstanta metka : vybor.varianty().get(i).metki()) {
                metki.put(metka.znachenie(), nachalo);
            }
        }

        otmetitStroku(vybor.selektor());
        method.visitVarInsn(ILOAD, slots.get(key(vybor.selektor())));
        method.visitLookupSwitchInsn(inache, metki.keySet().stream().mapToInt(Integer::intValue).toArray(),
                metki.values().toArray(Label[]::new));

        // Записываем ветви по порядку, включая вложенные ВЫБОР, через явный стек.
        ochered.push(() -> method.visitLabel(konec));
        if (vybor.inache() != null) {
            ochered.push(() -> zapisatOperator(vybor.inache(), ochered));
            ochered.push(() -> method.visitLabel(inache));
        }
        for (int i = vetvi.length - 1; i >= 0; i--) {
            Derevo.Variant variant = vybor.varianty().get(i);
            Label nachalo = vetvi[i];
            ochered.push(() -> method.visitJumpInsn(GOTO, konec));
            ochered.push(() -> zapisatOperator(variant.telo(), ochered));
            ochered.push(() -> method.visitLabel(nachalo));
        }
    }

    private void zapisatVyrazhenie(Derevo.Vyrazhenie vyrazhenie) {
        // Инструкция операции откладывается, пока оба операнда не попадут на стек JVM.
        var operandy = new ArrayDeque<Object>();
        operandy.push(vyrazhenie);
        while (!operandy.isEmpty()) {
            Object uzel = operandy.pop();
            if (uzel instanceof Derevo.Imya imya) {
                otmetitStroku(imya.leksema());
                method.visitVarInsn(ILOAD, slots.get(key(imya.leksema())));
            } else if (uzel instanceof Derevo.Konstanta konstanta) {
                otmetitStroku(konstanta.leksema());
                pushInt(konstanta.znachenie());
            } else if (uzel instanceof Derevo.Operaciya operaciya) {
                operandy.push(operaciya.znak());
                operandy.push(operaciya.pravyy());
                operandy.push(operaciya.levyy());
            } else if (uzel instanceof Leksema znak) {
                otmetitStroku(znak);
                zapisatZnak(znak);
            }
        }
    }

    private void otmetitStroku(Leksema leksema) {
        int stroka = leksema.stroka();
        // В LineNumberTable JVM номер строки занимает два байта.
        if (stroka <= 0 || stroka > 65535 || stroka == poslednyayaStroka) {
            return;
        }
        Label metka = new Label();
        method.visitLabel(metka);
        method.visitLineNumber(stroka, metka);
        poslednyayaStroka = stroka;
    }

    private void zapisatZnak(Leksema znak) {
        switch (znak.vid()) {
            case PLUS -> method.visitInsn(IADD);
            case MINUS -> method.visitInsn(ISUB);
            case UMNOZHENIE -> method.visitInsn(IMUL);
            case DELENIE -> method.visitInsn(IDIV);
            case STEPEN -> {
                usesPower = true;
                method.visitMethodInsn(INVOKESTATIC, CLASS_NAME, "powInt", "(II)I", false);
            }
            default -> throw new IllegalArgumentException("Неизвестная операция " + znak.tekst());
        }
    }

    private void pushInt(int value) {
        if (value >= -1 && value <= 5) {
            method.visitInsn(ICONST_0 + value);
        } else if (value >= Byte.MIN_VALUE && value <= Byte.MAX_VALUE) {
            method.visitIntInsn(BIPUSH, value);
        } else if (value >= Short.MIN_VALUE && value <= Short.MAX_VALUE) {
            method.visitIntInsn(SIPUSH, value);
        } else {
            method.visitLdcInsn(value);
        }
    }

    private void printValue(String name, int index) {
        method.visitFieldInsn(GETSTATIC, "java/lang/System", "out", "Ljava/io/PrintStream;");
        method.visitLdcInsn(name + "=");
        method.visitMethodInsn(INVOKEVIRTUAL, "java/io/PrintStream", "print", "(Ljava/lang/String;)V", false);
        method.visitFieldInsn(GETSTATIC, "java/lang/System", "out", "Ljava/io/PrintStream;");
        method.visitVarInsn(ILOAD, index);
        method.visitMethodInsn(INVOKEVIRTUAL, "java/io/PrintStream", "println", "(I)V", false);
    }

    private static void emitPowerMethod(ClassWriter writer) {
        var code = writer.visitMethod(ACC_PRIVATE | ACC_STATIC, "powInt", "(II)I", null, null);
        Label init = new Label();
        Label loop = new Label();
        Label square = new Label();
        Label done = new Label();
        code.visitCode();
        code.visitVarInsn(ILOAD, 1);
        code.visitJumpInsn(IFGE, init);
        code.visitTypeInsn(NEW, "java/lang/ArithmeticException");
        code.visitInsn(DUP);
        code.visitLdcInsn("Отрицательная степень в целочисленном выражении");
        code.visitMethodInsn(INVOKESPECIAL, "java/lang/ArithmeticException", "<init>", "(Ljava/lang/String;)V", false);
        code.visitInsn(ATHROW);

        // Двоичное возведение в степень: слоты 0 и 1 — основание и показатель, слот 2 — результат.
        code.visitLabel(init);
        code.visitInsn(ICONST_1);
        code.visitVarInsn(ISTORE, 2);
        code.visitLabel(loop);
        code.visitVarInsn(ILOAD, 1);
        code.visitJumpInsn(IFEQ, done);
        code.visitVarInsn(ILOAD, 1);
        code.visitInsn(ICONST_1);
        code.visitInsn(IAND);
        code.visitJumpInsn(IFEQ, square);
        code.visitVarInsn(ILOAD, 2);
        code.visitVarInsn(ILOAD, 0);
        code.visitInsn(IMUL);
        code.visitVarInsn(ISTORE, 2);
        code.visitLabel(square);
        code.visitVarInsn(ILOAD, 0);
        code.visitVarInsn(ILOAD, 0);
        code.visitInsn(IMUL);
        code.visitVarInsn(ISTORE, 0);
        code.visitVarInsn(ILOAD, 1);
        code.visitInsn(ICONST_1);
        code.visitInsn(IUSHR);
        code.visitVarInsn(ISTORE, 1);
        code.visitJumpInsn(GOTO, loop);
        code.visitLabel(done);
        code.visitVarInsn(ILOAD, 2);
        code.visitInsn(IRETURN);
        code.visitMaxs(0, 0);
        code.visitEnd();
    }

    private static String key(Leksema leksema) {
        return leksema.tekst().toLowerCase(Locale.ROOT);
    }
}

