package com.ghost.keys;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class Suggestions {

    private static final String DICT_EN =
            "the of and to in is you that it he was for on are as with his they at be this have from "
          + "or one had by word but not what all were we when your can said there use an each which she "
          + "do how their if will up other about out many then them these so some her would make like him "
          + "into time has look two more write go see number no way could people my than first water been "
          + "call who its now find long down day did get come made may part over new sound take only little "
          + "work know place year live me back give most very after thing our just name good sentence man "
          + "think say great where help through much before line right too mean old any same tell boy follow "
          + "came want show also around form three small set put end does another well large must big even "
          + "such because turn here why ask went men read need land different home us move try kind hand "
          + "picture again change off play spell air away animal house point page letter mother answer found "
          + "study still learn should world high every near add food between own below country plant last "
          + "school father keep tree never start city earth eye light thought head under story saw left few "
          + "while along might close something seem next hard open example begin life always those both paper "
          + "together got group often run important until children side feet car mile night walk white sea "
          + "began grow took river four carry state once book hear stop without second later miss idea enough "
          + "eat face watch far really almost let above girl sometimes mountain cut young talk soon list song "
          + "being leave family hello thanks please sorry yes no ok okay good morning evening night today "
          + "tomorrow yesterday week month hour minute second phone message call photo video music work home "
          + "money time people friend family brother sister mother father son daughter name address email "
          + "password account internet network wifi battery charge screen keyboard language arabic english "
          + "translate search open close send receive delete download upload update install remove share "
          + "settings camera gallery contact number country city street school university doctor hospital "
          + "market shop price cheap expensive small large new old fast slow hot cold clean dirty happy sad "
          + "angry tired hungry thirsty beautiful ugly easy difficult important possible impossible";

    private static final String DICT_AR =
            "من في على إلى عن أن إن كان كانت هذا هذه ذلك التي الذي ما لا هو هي أنا نحن أنت هم مع كل بعض غير "
          + "بين قد لقد ثم أو و لكن كيف لماذا متى أين هل نعم شكرا من فضلك ممكن أحب أكره ذهب جاء رأى قال أخذ "
          + "أعطى عمل درس كتب قرأ سمع كلام بيت مدرسة كتاب قلم ماء طعام خبز شاي قهوة صباح مساء ليل نهار يوم "
          + "أسبوع شهر سنة ساعة دقيقة وقت رجل امرأة ولد بنت طفل صديق أخ أخت أم أب ابن ابنة يد رجل عين رأس "
          + "قلب كبير صغير جديد قديم جميل سيء سريع بطيء حار بارد قريب بعيد فوق تحت أمام خلف يمين شمال هنا "
          + "هناك الآن دائما أبدا كثير قليل جدا أيضا فقط ربما لأن إذا حتى بعد قبل بين خلال حول ضد نحو منذ "
          + "خير شر حب كره فرح حزن أمل خوف قوة ضعف صحة مرض سعادة تعب نوم عمل دراسة لعب سفر رجوع وصول خروج "
          + "دخول شراء بيع دفع حساب سعر سوق متجر طبيب مستشفى سيارة طائرة قطار طريق شارع مدينة قرية بلد عالم "
          + "سماء أرض شمس قمر نجم بحر نهر جبل شجرة وردة مطر ريح ثلج نار هواء ضوء ظلام لون أحمر أزرق أخضر أصفر "
          + "أسود أبيض رقم هاتف رسالة صورة فيديو موسيقى أكل شرب نعم لا تمام حسنا";

    private final SharedPreferences sp;
    private final List<String> dict = new ArrayList<>();
    private final List<String> learned = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();

    public Suggestions(Context c) {
        sp = Prefs.get(c);
        for (String w : DICT_EN.split(" ")) if (!w.isEmpty()) dict.add(w);
        for (String w : DICT_AR.split(" ")) if (!w.isEmpty()) dict.add(w);
        loadLearned();
    }

    private void loadLearned() {
        learned.clear();
        counts.clear();
        try {
            JSONObject o = new JSONObject(sp.getString("words", "{}"));
            List<String> keys = new ArrayList<>();
            for (Iterator<String> it = o.keys(); it.hasNext(); ) keys.add(it.next());
            Collections.sort(keys, new Comparator<String>() {
                @Override
                public int compare(String a, String b) {
                    return o.optInt(b, 0) - o.optInt(a, 0);
                }
            });
            for (String k : keys) {
                learned.add(k);
                counts.add(o.optInt(k, 0));
            }
        } catch (Exception ignored) {
        }
    }

    public void learn(String word) {
        if (word == null) return;
        String w = word.trim().toLowerCase();
        if (w.length() < 2) return;
        try {
            JSONObject o = new JSONObject(sp.getString("words", "{}"));
            o.put(w, o.optInt(w, 0) + 1);
            if (o.length() > 400) {
                List<String> keys = new ArrayList<>();
                for (Iterator<String> it = o.keys(); it.hasNext(); ) keys.add(it.next());
                Collections.sort(keys, new Comparator<String>() {
                    @Override
                    public int compare(String a, String b) {
                        return o.optInt(b, 0) - o.optInt(a, 0);
                    }
                });
                for (int i = 400; i < keys.size(); i++) o.remove(keys.get(i));
            }
            sp.edit().putString("words", o.toString()).apply();
            loadLearned();
        } catch (Exception ignored) {
        }
    }

    public String glide(String path) {
        if (path == null || path.length() < 2) return null;
        String p = path.toLowerCase();
        String best = null;
        int bestScore = 0;
        for (String w : learned) {
            int sc = glideScore(w, p) + 8;
            if (sc > bestScore) {
                bestScore = sc;
                best = w;
            }
        }
        for (String w : dict) {
            int sc = glideScore(w, p);
            if (sc > bestScore) {
                bestScore = sc;
                best = w;
            }
        }
        return bestScore > 0 ? best : null;
    }

    private int glideScore(String word, String rawPath) {
        if (word.length() < 2 || rawPath.length() < 2) return 0;
        String w = fold(word);
        String path = fold(rawPath);
        if (w.charAt(0) != path.charAt(0)) return 0;
        if (w.charAt(w.length() - 1) != path.charAt(path.length() - 1)) return 0;
        boolean fingerWentThrough = isSubsequence(w, path);
        boolean fingerSkipped = isSubsequence(path, w);
        if (!fingerWentThrough && !fingerSkipped) return 0;
        int diff = Math.abs(path.length() - w.length());
        return 60 - diff * 3;
    }

    private static boolean isSubsequence(String small, String big) {
        int i = 0;
        for (int j = 0; j < big.length() && i < small.length(); j++) {
            if (big.charAt(j) == small.charAt(i)) i++;
        }
        return i == small.length();
    }

    private static String fold(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') c = '\u0627';
            else if (c == '\u0626' || c == '\u0649') c = '\u064A';
            else if (c == '\u0624') c = '\u0648';
            else if (c == '\u0629') c = '\u0647';
            sb.append(c);
        }
        return sb.toString();
    }

    public List<String> query(String prefix, int max) {
        List<String> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) return out;
        String p = prefix.toLowerCase();
        for (String w : learned) {
            if (out.size() >= max) break;
            if (w.startsWith(p) && !w.equals(p) && !out.contains(w)) out.add(w);
        }
        for (String w : dict) {
            if (out.size() >= max) break;
            if (w.startsWith(p) && !w.equals(p) && !out.contains(w)) out.add(w);
        }
        return out;
    }
}
