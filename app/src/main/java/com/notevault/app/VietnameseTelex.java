package com.notevault.app;




/**
 * Vietnamese Telex input for hardware keyboards on BB10.
 *
 * BB10's system IMF (with Vietnamese prediction) only applies to native
 * Cascades apps; Android-runtime apps receive raw hardware key events, so
 * diacritics cannot be typed the normal way. This helper implements the
 * classic Telex rules as a word-level text transform:
 *
 *   dd -> đ     aa -> â    aw -> ă    ee -> ê
 *   oo -> ô     ow -> ơ    uw -> ư
 *   trailing tone keys:  s (sắc)  f (huyền)  x (hỏi)  j (ngã)  z (ngang)
 *
 * Example:  dduowngs -> đương     chaos -> chào     vieetj -> viết
 *
 * The transform only fires when the trailing word ends with a Telex key,
 * and ordinary words that don't form a valid Telex sequence are left
 * untouched. Enable/disable via {@link #enabled} (wired to Settings).
 */
public final class VietnameseTelex {

    /** Global switch — activities set this from Settings preferences. */
    public static volatile boolean enabled = true;

    /** Characters that may trigger a transform when typed at word end. */
    private static final String TELEX_KEYS = "aweeouu dsfxjz".replace(" ", "");
    private static final String VOWELS = "aeiouyăâêôơưáàảãắằẳẵấầẩẫéèẻẽếềểễ"
            + "íìỉĩóòỏõốồổỗớờởỡúùủũứừửữýỳỷỹ";

    private static final String[][] PAIRS = {
            {"dd", "đ"}, {"aa", "â"}, {"aw", "ă"}, {"ee", "ê"},
            {"oo", "ô"}, {"ow", "ơ"}, {"uw", "ư"},
    };
    private static final char[] TONE_BASE = {
            'a', 'ă', 'â', 'e', 'ê', 'i', 'o', 'ô', 'ơ', 'u', 'ư', 'y',
            'A', 'Ă', 'Â', 'E', 'Ê', 'I', 'O', 'Ô', 'Ơ', 'U', 'Ư', 'Y',
    };
    private static final char[][] TONE_MARKS = {
            // s sắc, f huyền, x hỏi, j ngã (hoặc nặng nếu vần kết thúc p/t/c/ch), z ngang
            {'á', 'à', 'ả', 'ã', 'ạ'}, {'ắ', 'ằ', 'ẳ', 'ẵ', 'ặ'}, {'ấ', 'ầ', 'ẩ', 'ẫ', 'ậ'},
            {'é', 'è', 'ẻ', 'ẽ', 'ẹ'}, {'ế', 'ề', 'ể', 'ễ', 'ệ'},
            {'í', 'ì', 'ỉ', 'ĩ', 'ị'},
            {'ó', 'ò', 'ỏ', 'õ', 'ọ'}, {'ố', 'ồ', 'ổ', 'ỗ', 'ộ'}, {'ớ', 'ờ', 'ở', 'ỡ', 'ợ'},
            {'ú', 'ù', 'ủ', 'ũ', 'ụ'}, {'ứ', 'ừ', 'ử', 'ữ', 'ự'},
            {'ý', 'ỳ', 'ỷ', 'ỹ', 'ỵ'},
            {'Á', 'À', 'Ả', 'Ã', 'Ạ'}, {'Ắ', 'Ằ', 'Ẳ', 'Ẵ', 'Ặ'}, {'Ấ', 'Ầ', 'Ẩ', 'Ẫ', 'Ậ'},
            {'É', 'È', 'Ẻ', 'Ẽ', 'Ẹ'}, {'Ế', 'Ề', 'Ể', 'Ễ', 'Ệ'},
            {'Í', 'Ì', 'Ỉ', 'Ĩ', 'Ị'},
            {'Ó', 'Ò', 'Ỏ', 'Õ', 'Ọ'}, {'Ố', 'Ồ', 'Ổ', 'Ỗ', 'Ộ'}, {'Ớ', 'Ờ', 'Ở', 'Ỡ', 'Ợ'},
            {'Ú', 'Ù', 'Ủ', 'Ũ', 'Ụ'}, {'Ứ', 'Ừ', 'Ử', 'Ữ', 'Ự'},
            {'Ý', 'Ỳ', 'Ỷ', 'Ỹ', 'Ỵ'},
    };

    private VietnameseTelex() {}

    /**
     * Transform a trailing word (letters only) if it forms a valid Telex
     * sequence. Returns {@code null} when nothing should change.
     */
    public static String transformWord(String word) {
        if (word == null || word.length() < 2) return null;
        char last = Character.toLowerCase(word.charAt(word.length() - 1));
        if (TELEX_KEYS.indexOf(last) < 0) return null;

        String lower = word.toLowerCase();
        String out;

        if ("sfxjz".indexOf(last) >= 0 && lower.length() >= 3) {
            String core = applyAllPairs(lower.substring(0, lower.length() - 1));
            if (core == null) return null;
            out = applyTone(core, last);
        } else {
            out = applyAllPairs(lower);
        }
        if (out == null || out.equals(word)) return null;

        // restore per-position case from the original word
        StringBuilder sb = new StringBuilder(out.length());
        for (int i = 0; i < out.length(); i++) {
            char c = out.charAt(i);
            if (i < word.length() && Character.isUpperCase(word.charAt(i))) {
                c = Character.toUpperCase(c);
            }
            sb.append(c);
        }
        return sb.toString();
    }

    /** Leftmost Telex pair replacement, e.g. "dduowng" -> "đuơng". */
    private static String applyPair(String w) {
        for (String[] p : PAIRS) {
            int idx = w.indexOf(p[0]);
            if (idx >= 0) return w.substring(0, idx) + p[1] + w.substring(idx + 2);
        }
        return null;
    }

    /** Apply leftmost Telex pairs repeatedly; returns w unchanged if no pair. */
    private static String applyAllPairs(String w) {
        String prev = w;
        while (true) {
            String next = applyPair(prev);
            if (next == null) return prev;
            prev = next;
        }
    }

    /** Apply a tone mark on the vowel carrying the tone ("âm chính"):
     *  the LAST vowel of the final vowel group when that vowel is
     *  ê/ô/ơ/â ("iê","yê","uô","uơ","ươ" pairs and their 3-char forms),
     *  otherwise the FIRST vowel of the group ("hoa"->ò, "cháo"->á,
     *  "rầu"->ầ). */
    private static String applyTone(String w, char tone) {
        int last = -1;
        for (int i = w.length() - 1; i >= 0; i--) {
            if (isVowel(w.charAt(i))) { last = i; break; }
        }
        if (last < 0) return null;
        int start = last;
        while (start > 0 && isVowel(w.charAt(start - 1))) start--;
        char lastBase = baseVowel(w.charAt(last));
        String group = w.substring(start, last + 1).toLowerCase();
        String coreLower = w.toLowerCase();
        boolean endsStop = coreLower.endsWith("p") || coreLower.endsWith("t")
                || coreLower.endsWith("c") || coreLower.endsWith("ch");
        int toneIdx = (tone == 'j' && endsStop) ? 4 : "sfxj".indexOf(tone);
        boolean lastIsMain = "êôơâ".indexOf(Character.toLowerCase(lastBase)) >= 0
                || (group.length() >= 3 && lastBase == 'e'); // "uye" -> ế
        int target = lastIsMain ? last : start;
        char c = w.charAt(target);
        char baseC = Character.toLowerCase(c);
        // "uye" group: the plain 'e' represents ê — e + tone key = ê + tone
        if (baseC == 'e' && group.equals("uye")) {
            int êRow = 4; // TONE_MARKS row for ê ('ế','ề','ể','ễ')
            char replacement = TONE_MARKS[êRow][toneIdx];
            if (Character.isUpperCase(c)) replacement = Character.toUpperCase(replacement);
            return w.substring(0, target) + replacement + w.substring(target + 1);
        }
        for (int v = 0; v < TONE_BASE.length; v++) {
            if (c == TONE_BASE[v]) {
                char replacement = TONE_MARKS[v % 12][toneIdx];
                if (v >= 12) replacement = Character.toUpperCase(replacement);
                return w.substring(0, target) + replacement + w.substring(target + 1);
            }
        }
        return null;
    }

    /** Map a (possibly toned) vowel to its base vowel (lowercase). */
    private static char baseVowel(char c) {
        for (int base = 0; base < 12; base++) {
            if (c == TONE_BASE[base]) return TONE_BASE[base];
            for (int k = 0; k < 4; k++) {
                if (c == TONE_MARKS[base][k]) return TONE_BASE[base];
                if (c == Character.toUpperCase(TONE_MARKS[base][k]))
                    return TONE_BASE[base];
            }
        }
        if (VOWELS.indexOf(Character.toLowerCase(c)) >= 0)
            return Character.toLowerCase(c);
        return c;
    }

    private static boolean isVowel(char c) {
        return VOWELS.indexOf(Character.toLowerCase(c)) >= 0;
    }

}