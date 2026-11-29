package com.familyfriendly30;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Catches swear words for the swear jar, and cleans any that slip into the AI's replies. */
public final class SwearFilter {
    private SwearFilter() {}

    // Word stems; matched at the start of a word so "class" or "assassin" don't trigger, but "f*cking" variants do.
    private static final String[] STEMS = {
            "fuck", "fuk", "fck", "fuc", "shit", "sht", "bitch", "biatch", "bastard", "dick", "cock", "cunt",
            "piss", "wank", "twat", "bollock", "prick", "slut", "whore", "motherf", "bullshit", "dammit",
            "goddamn", "damn", "crap", "arse", "asshole", "ass", "hell", "bloody", "wtf", "stfu", "omfg", "lmfao",
    };

    // Words that start with a stem but are fine.
    private static final String[] ALLOWED = {
            "hello", "hellow", "shell", "assist", "assassin", "asset", "assume", "assemble", "assert", "assign",
            "associat", "pissed", "dickens", "cockatoo", "cockroach", "crappie", "hellas", "assess", "assort",
    };

    private static final Pattern WORD = Pattern.compile("[a-z0-9*@$!]+");

    private static String normalise(String word) {
        return word.replace('@', 'a').replace('$', 's').replace('0', 'o').replace('1', 'i')
                .replace('3', 'e').replace('!', 'i').replace("*", "");
    }

    private static boolean isSwear(String rawWord) {
        String w = normalise(rawWord);
        if (w.isEmpty()) return false;
        for (String ok : ALLOWED) {
            if (w.startsWith(ok)) return false;
        }
        for (String stem : STEMS) {
            if (stem.equals("ass") || stem.equals("hell") || stem.equals("crap") || stem.equals("piss")
                    || stem.equals("dick") || stem.equals("cock") || stem.equals("prick")) {
                // Short stems must be the whole word (or a plural/-y variant) to avoid false positives.
                if (w.equals(stem) || w.equals(stem + "s") || w.equals(stem + "y") || w.equals(stem + "es")
                        || w.equals(stem + "hole") || w.equals(stem + "holes")) return true;
            } else if (w.startsWith(stem)) {
                return true;
            }
        }
        return false;
    }

    public static boolean containsSwear(String text) {
        Matcher m = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            if (isSwear(m.group())) return true;
        }
        return false;
    }

    /** Replaces swears with wholesome alternatives. */
    public static String clean(String text) {
        StringBuilder out = new StringBuilder();
        String lower = text.toLowerCase(Locale.ROOT);
        Matcher ml = WORD.matcher(lower);
        int last = 0;
        while (ml.find()) {
            if (isSwear(ml.group())) {
                out.append(text, last, ml.start()).append("fudge");
                last = ml.end();
            }
        }
        out.append(text.substring(last));
        return out.toString();
    }
}
