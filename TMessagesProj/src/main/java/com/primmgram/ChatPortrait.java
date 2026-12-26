/* PrimmGram, GPL v2 or later. */
package com.primmgram;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Counts one chat. Nothing here knows about Android or the network. */
public final class ChatPortrait {
    private static final int SHORTEST_WORD = 4, LONGEST_WORD = 24;
    private static final Set<String> DULL = new HashSet<>(Arrays.asList((
            "если тебя тебе меня мной тобой чтобы потом тоже только когда куда чего него неё нему этот этого этом этой "
            + "этому этим эти было были была быть есть будет буду будем будешь будут как-то просто вообще сейчас теперь "
            + "очень можно надо нужно может могу можешь потому почему зачем какой какая какие какое такой такая такие "
            + "такое нету даже ещё уже этих всех всем всего всё-таки или либо чтоб вроде типа короче ведь него ним ними "
            + "свой своя свои своё твой твоя твои моей моего моих мной нами вами вас нас наш ваш через после перед себя "
            + "себе один одна одно тогда там тут здесь хотя пока много мало больше меньше блин ладно хорошо давай "
            + "that this with have from your what just like will they there when then about would were been them than "
            + "some dont cant into also only very here want know https http").replace('ё', 'е').split(" ")));

    public static final class Count {
        public final String name;
        public final int times;

        Count(String name, int times) {
            this.name = name;
            this.times = times;
        }
    }

    private final Map<Long, Integer> people = new HashMap<>();
    private final Map<String, Integer> words = new HashMap<>(), emoji = new HashMap<>();
    private final TreeSet<Integer> days = new TreeSet<>();
    public final int[] hours = new int[24];
    public int total;

    /** @param day days since the epoch in local time */
    public void add(long from, int day, int hour, String text, List<String> signs) {
        total++;
        people.put(from, from(from) + 1);
        days.add(day);
        hours[hour]++;
        for (String sign : signs) count(emoji, sign);
        if (text == null || text.isEmpty()) return;
        // Links and addresses are not words.
        for (String word : text.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("\\S*(://|@)\\S*|\\S+\\.\\S+", " ").split("[^\\p{L}]+")) {
            if (word.length() >= SHORTEST_WORD && word.length() <= LONGEST_WORD && !DULL.contains(word)) count(words, word);
        }
    }

    private static void count(Map<String, Integer> counts, String name) {
        final Integer before = counts.get(name);
        counts.put(name, before == null ? 1 : before + 1);
    }

    /** Written at least twice, the most frequent first. */
    public List<Count> topWords(int limit) {
        return top(words, limit, 2);
    }

    public List<Count> topEmoji(int limit) {
        return top(emoji, limit, 1);
    }

    private static List<Count> top(Map<String, Integer> counts, int limit, int least) {
        final ArrayList<Count> sorted = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() >= least) sorted.add(new Count(entry.getKey(), entry.getValue()));
        }
        Collections.sort(sorted, (a, b) -> a.times != b.times ? b.times - a.times : a.name.compareTo(b.name));
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }

    /** Ids of the people who wrote most. */
    public List<Long> topPeople(int limit) {
        final ArrayList<Long> sorted = new ArrayList<>(people.keySet());
        Collections.sort(sorted, (a, b) -> people.get(b) != people.get(a).intValue() ? people.get(b) - people.get(a) : a.compareTo(b));
        return sorted.subList(0, Math.min(limit, sorted.size()));
    }

    public int from(long id) {
        final Integer count = people.get(id);
        return count == null ? 0 : count;
    }

    public int days() {
        return days.size();
    }

    /** The longest run of days without a pause. */
    public int longestRun() {
        int best = 0, run = 0, before = Integer.MIN_VALUE;
        for (int day : days) {
            run = day == before + 1 ? run + 1 : 1;
            best = Math.max(best, run);
            before = day;
        }
        return best;
    }

    public int busiestHour() {
        int best = 0;
        for (int hour = 1; hour < 24; hour++) if (hours[hour] > hours[best]) best = hour;
        return best;
    }
}
