package com.eticaret.pattern.search;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Kullanıcının cümlesini çözümler: bütçe, anahtar kelimeler ve eş anlamlılar. */
public final class QueryAnalyzer {

    static final Locale TR = Locale.forLanguageTag("tr-TR");
    static final Pattern NUMBER = Pattern.compile(
            "(?<![\\d.,])(\\d{1,3}+(?:\\.\\d{3})++|\\d++)(?:,\\d+)?+\\s*(bin|k\\b)?"
            + "(?!\\s*(?:gb|tb|mb|mah|inç|inc|hz|mp|cm|mm|w\\b|\"))");
    static final Set<String> STOP_WORDS = Set.of(
            "bir", "için", "icin", "ile", "bana", "beni", "lazım", "lazim", "istiyorum", "arıyorum", "ariyorum",
            "altında", "altinda", "kadar", "fazla", "olan", "gibi", "çok", "cok", "iyi", "uygun", "ucuz", "öner",
            "önerir", "misin", "var", "mı", "mi", "ne", "bütçem", "bütçe", "bütçeyle", "lira", "civarı", "civarında",
            "olsun", "şey", "sey", "almak", "alacağım", "alacagim", "hediye", "güzel", "en", "ve", "veya", "da", "de");

    private QueryAnalyzer() {
    }

    /** "20 bin", "20.000 TL", "15000", "3k" gibi ifadelerden bütçeyi çıkarır. */
    public static Optional<BigDecimal> parseBudget(String query) {
        Matcher m = NUMBER.matcher(query.toLowerCase(TR));
        while (m.find()) {
            BigDecimal value = new BigDecimal(m.group(1).replace(".", ""));
            if (m.group(2) != null) {
                value = value.multiply(BigDecimal.valueOf(1000));
            }
            if (value.compareTo(BigDecimal.valueOf(100)) >= 0) {   // "2 kişilik", "14 inç" bütçe değildir
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }

    /**
     * Kurallı aramanın "eş anlamlılar sözlüğü": kullanıcı "PC" ya da "oyun" yazınca
     * katalogda geçen kelimelere (bilgisayar, monitör, klavye...) de bakılır.
     * Sol taraf, sorgudaki kelimenin başlangıcıdır; sağ taraf ürünlerde aranacak köklerdir.
     */
    static final Map<List<String>, List<String>> SYNONYMS = Map.ofEntries(
            Map.entry(List.of("pc", "bilgisayar", "laptop", "notebook", "dizüstü", "computer"),
                    List.of("bilgi", "dizüs", "lapto")),
            Map.entry(List.of("oyun", "oyna", "gaming", "game"),
                    List.of("bilgi", "monit", "klavy", "mouse", "kulak")),
            Map.entry(List.of("okul", "ders", "üniversite", "öğrenci", "ödev", "sınav"),
                    List.of("ders", "bilgi", "table", "çanta")),
            Map.entry(List.of("müzik", "şarkı", "podcast", "sessiz", "gürültü", "dikkat"),
                    List.of("kulak", "gürül")),
            Map.entry(List.of("yazılım", "kod", "program"),
                    List.of("yazıl", "kod", "mimar", "refac", "tasar")),
            Map.entry(List.of("telefon", "cep"), List.of("telef")),
            Map.entry(List.of("masa"), List.of("monit", "klavy", "mouse", "hub")),
            Map.entry(List.of("şarj", "pil"), List.of("power", "pil")),
            Map.entry(List.of("toplantı", "online", "görüntülü"), List.of("kamer", "web")));

    /**
     * Sorgudaki her anlamlı kelime için aranacak kökleri çıkarır.
     * Anahtar: kullanıcının yazdığı kelime (gerekçede gösterilir); değer: kökler.
     * "kulaklığı" -> [kulak], "PC" -> [bilgi, dizüs, lapto].
     */
    public static Map<String, List<String>> keywords(String query) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (String w : words(query)) {
            if (STOP_WORDS.contains(w) || w.matches("\\d+\\p{L}*|tl|bin\\p{L}*|lira\\p{L}*")) {
                continue;
            }
            List<String> stems = new ArrayList<>();
            if (w.length() >= 3) {
                stems.add(w.substring(0, w.length() >= 6 ? 5 : Math.min(w.length(), 4)));
            }
            SYNONYMS.forEach((triggers, extra) -> {
                if (triggers.stream().anyMatch(w::startsWith)) {
                    extra.stream().filter(e -> !stems.contains(e)).forEach(stems::add);
                }
            });
            if (!stems.isEmpty()) {
                result.putIfAbsent(w, stems);
            }
        }
        return result;
    }

    public static List<String> words(String text) {
        if (text == null) {
            return List.of();
        }
        return List.of(text.toLowerCase(TR).split("[^\\p{L}\\p{N}]+")).stream().filter(w -> !w.isBlank()).toList();
    }
}
