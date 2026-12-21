import com.github.javaparser.JavaToken;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.CompactConstructorDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Java kodu için Visual Studio "Code Metrics" karşılıklarını hesaplar.
 *
 *  - Cyclomatic Complexity (CC): her metot için 1 + karar noktası
 *    (if, for, foreach, while, do, case, catch, ?:, &&, ||). Sınıf değeri = metotların toplamı.
 *  - Maintainability Index (MI): Visual Studio formülü, metot bazında
 *    MI = max(0, (171 - 5.2 ln(HV) - 0.23 CC - 16.2 ln(LOC)) * 100 / 171).
 *    Sınıf değeri = metotlarının ortalaması. HV = Halstead hacmi.
 *  - Depth of Inheritance (DIT): derlenmiş sınıflardan yansıma (reflection) ile;
 *    Object'ten türeyen sınıf = 1, arayüz = 0.
 *  - Class Coupling: sınıfın kullandığı farklı tiplerin sayısı (java.lang ve kendisi hariç,
 *    anotasyonlar hariç).
 *  - LOC: boş ve yorum olmayan kaynak satırları.
 *
 * Kullanım:
 *   java -cp javaparser-core.jar KodMetrikleri.java <kaynakKlasörü> <sınıfYolu> <çıktı.csv>
 */
public class KodMetrikleri {

    record Satir(String sinif, String paket, int loc, int cc, int maxCc, double mi, int dit, int coupling, int metot) {}

    public static void main(String[] args) throws Exception {
        Path src = Path.of(args[0]);
        List<URL> urls = new ArrayList<>();
        for (String p : args[1].split(File.pathSeparator)) {
            if (!p.isBlank()) urls.add(new File(p).toURI().toURL());
        }
        ClassLoader loader = new URLClassLoader(urls.toArray(URL[]::new), null);
        StaticJavaParser.getParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);

        List<Satir> satirlar = new ArrayList<>();
        try (Stream<Path> files = Files.walk(src)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                CompilationUnit cu = StaticJavaParser.parse(f);
                String pkg = cu.getPackageDeclaration().map(d -> d.getNameAsString()).orElse("");
                for (TypeDeclaration<?> type : cu.getTypes()) {
                    satirlar.add(olc(type, pkg, loader));
                }
            }
        }
        StringBuilder csv = new StringBuilder("sinif,paket,loc,cc,max_metot_cc,mi,dit,coupling,metot\n");
        for (Satir s : satirlar) {
            csv.append(String.format(Locale.ROOT, "%s,%s,%d,%d,%d,%.1f,%d,%d,%d%n",
                    s.sinif(), s.paket(), s.loc(), s.cc(), s.maxCc(), s.mi(), s.dit(), s.coupling(), s.metot()));
        }
        Files.writeString(Path.of(args[2]), csv);
        System.out.println(satirlar.size() + " tip ölçüldü -> " + args[2]);
    }

    static Satir olc(TypeDeclaration<?> type, String pkg, ClassLoader loader) {
        List<CallableDeclaration> metotlar = type.findAll(CallableDeclaration.class);
        int toplamCc = 0, maxCc = 0;
        double miToplam = 0;
        int miSayisi = 0;
        for (CompactConstructorDeclaration k : type.findAll(CompactConstructorDeclaration.class)) {
            int cc = cc(k);   // record'ların kısa kurucuları da metot sayılır
            toplamCc += cc;
            maxCc = Math.max(maxCc, cc);
            miToplam += mi(k, cc);
            miSayisi++;
        }
        for (CallableDeclaration<?> m : metotlar) {
            int cc = cc(m);
            toplamCc += cc;
            maxCc = Math.max(maxCc, cc);
            if (m.isAbstract() || (m.isMethodDeclaration() && m.asMethodDeclaration().getBody().isEmpty())) {
                continue;   // gövdesiz (arayüz) metotlar MI ortalamasına girmez
            }
            miToplam += mi(m, cc);
            miSayisi++;
        }
        double mi = miSayisi == 0 ? mi(type, Math.max(1, toplamCc)) : miToplam / miSayisi;
        if (type.isClassOrInterfaceDeclaration() && type.asClassOrInterfaceDeclaration().isInterface() && miSayisi == 0) {
            mi = 100;   // Visual Studio arayüzlere 100 verir
        }
        return new Satir(type.getNameAsString(), pkg, sloc(type), toplamCc, maxCc, mi,
                dit(pkg + "." + type.getNameAsString(), loader), coupling(type),
                metotlar.size() + type.findAll(CompactConstructorDeclaration.class).size());
    }

    static int cc(Node n) {
        int c = 1;
        c += n.findAll(IfStmt.class).size();
        c += n.findAll(ForStmt.class).size() + n.findAll(ForEachStmt.class).size();
        c += n.findAll(WhileStmt.class).size() + n.findAll(DoStmt.class).size();
        c += (int) n.findAll(SwitchEntry.class).stream().filter(e -> !e.getLabels().isEmpty()).count();
        c += n.findAll(CatchClause.class).size() + n.findAll(ConditionalExpr.class).size();
        c += (int) n.findAll(BinaryExpr.class).stream()
                .filter(b -> b.getOperator() == BinaryExpr.Operator.AND || b.getOperator() == BinaryExpr.Operator.OR)
                .count();
        return c;
    }

    static double mi(Node n, int cc) {
        Set<String> operatorler = new HashSet<>(), operandlar = new HashSet<>();
        int N1 = 0, N2 = 0;
        for (JavaToken t : n.getTokenRange().orElseThrow()) {
            JavaToken.Category k = t.getCategory();
            if (k.isWhitespaceOrComment()) continue;
            if (k == JavaToken.Category.IDENTIFIER || k == JavaToken.Category.LITERAL) {
                operandlar.add(t.getText());
                N2++;
            } else {
                operatorler.add(t.getText());
                N1++;
            }
        }
        int kelime = operatorler.size() + operandlar.size();
        double hv = (N1 + N2) * (Math.log(Math.max(2, kelime)) / Math.log(2));
        int loc = Math.max(1, sloc(n));
        double ham = 171 - 5.2 * Math.log(Math.max(1, hv)) - 0.23 * cc - 16.2 * Math.log(loc);
        return Math.max(0, ham * 100 / 171);
    }

    static int sloc(Node n) {
        Set<Integer> satirlar = new TreeSet<>();
        for (JavaToken t : n.getTokenRange().orElseThrow()) {
            if (!t.getCategory().isWhitespaceOrComment()) {
                t.getRange().ifPresent(r -> satirlar.add(r.begin.line));
            }
        }
        return satirlar.size();
    }

    static int dit(String fqn, ClassLoader loader) {
        try {
            Class<?> c = Class.forName(fqn, false, loader);
            if (c.isInterface()) return 0;
            int d = 0;
            for (Class<?> s = c.getSuperclass(); s != null; s = s.getSuperclass()) d++;
            return d;
        } catch (Throwable e) {
            return -1;
        }
    }

    static int coupling(TypeDeclaration<?> type) {
        Set<String> kendi = new HashSet<>();
        type.findAll(TypeDeclaration.class).forEach(t -> kendi.add(t.getNameAsString()));
        Set<String> tipler = new TreeSet<>();
        for (ClassOrInterfaceType t : type.findAll(ClassOrInterfaceType.class)) {
            String ad = t.getNameAsString();
            if (!kendi.contains(ad) && !JAVA_LANG.contains(ad)) tipler.add(ad);
        }
        return tipler.size();
    }

    static final Set<String> JAVA_LANG = Set.of("String", "Object", "Integer", "Long", "Boolean", "Double",
            "Character", "Byte", "Short", "Float", "Void", "Number", "Math", "System", "Class", "Enum", "Record",
            "Override", "Exception", "RuntimeException", "Throwable", "Iterable", "Comparable", "Runnable",
            "StringBuilder", "Thread", "Deprecated", "SuppressWarnings", "FunctionalInterface",
            "IllegalArgumentException", "IllegalStateException");
}
