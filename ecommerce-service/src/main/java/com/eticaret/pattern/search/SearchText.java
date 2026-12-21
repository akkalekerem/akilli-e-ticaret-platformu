package com.eticaret.pattern.search;

import java.math.BigDecimal;
import java.text.NumberFormat;

/** Arama cevaplarındaki metinler için küçük yardımcılar. */
final class SearchText {

    private SearchText() {
    }

    static String clip(String s, int max) {
        String t = s.strip();
        return t.length() <= max ? t : t.substring(0, max - 1) + "…";
    }

    static String money(BigDecimal value) {
        NumberFormat f = NumberFormat.getNumberInstance(QueryAnalyzer.TR);
        f.setMaximumFractionDigits(0);
        return "₺" + f.format(value);
    }
}
