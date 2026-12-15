package com.devotedtex.crm.prospects;

import jakarta.validation.constraints.Size;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class ProspectTargetFit {
    record Criteria(@Size(max = 8) List<@Size(max = 100) String> industries,
                    @Size(max = 8) List<@Size(max = 100) String> markets,
                    @Size(max = 8) List<@Size(max = 100) String> products) {}

    record Check(String criterion, List<String> targets, List<String> mentions, String evidence, boolean stopped) {}
    record Assessment(int score, int matched, int total, List<Check> checks) {}
    record RankedProspect(SalesProspect prospect, Assessment targetFit) {}

    private final List<Criterion> criteria = new ArrayList<>();

    ProspectTargetFit(Criteria targets) {
        add("industry", targets.industries());
        add("market", targets.markets());
        add("product", targets.products());
    }

    boolean isEmpty() { return criteria.isEmpty(); }

    Assessment assess(SalesProspect prospect) {
        // Discovery can copy the requested market and type into these records.
        String evidence = normalize(prospect.getEvidence());
        List<Check> checks = criteria.stream().map(criterion -> criterion.check(evidence)).toList();
        int matched = (int) checks.stream().filter(check -> !check.mentions().isEmpty()).count();
        int total = checks.size();
        return new Assessment(total == 0 ? 0 : Math.round(100f * matched / total), matched, total, checks);
    }

    private void add(String key, List<String> values) {
        if (values == null) return;
        List<String> targets = values.stream().map(ProspectTargetFit::normalize)
            .filter(value -> !value.isBlank()).distinct().toList();
        if (!targets.isEmpty()) criteria.add(new Criterion(key, targets, targets.stream().map(ProspectTargetFit::phrase).toList()));
    }

    private static String normalize(String value) {
        return value == null ? "" : Normalizer.normalize(value, Normalizer.Form.NFKC).replaceAll("(?U)\\s+", " ").strip();
    }

    private static Pattern phrase(String value) {
        String literal = Pattern.quote(value);
        // Han text usually has no spaces between words.
        String expression = value.codePoints().anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN)
            ? literal : "(?<![\\p{L}\\p{N}])" + literal + "(?![\\p{L}\\p{N}])";
        return Pattern.compile(expression, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    private static final Pattern STOP = Pattern.compile(
        "(?iu)\\b(?:(?:stopped|ceased|discontinued|quit|no longer|not|never|doesn't|does not|don't|do not)\\s+(?:buy|order|purchas|sourc|us)(?:e|es|s|ing)?|discontinued|no longer needs?)\\b|(?:停止|不再|暂停|取消|不)(?:采购|订购|购买|使用|需要)");

    private static boolean negative(String text, Pattern product) {
        for (String clause : text.split("[.;!?。；！？]|(?i)\\b(?:but|however|instead)\\b|但是|改为")) {
            var stop = STOP.matcher(clause);
            while (stop.find()) {
                String tail = clause.substring(stop.end()).strip();
                if (product.matcher(tail).find() || tail.matches("(?i)(?:it|(?:the |this |that )?(?:fabric|material|product))?") ||
                    tail.matches("(?:该|这种|此)(?:面料|产品)") ||
                    (product.matcher(clause.substring(0,stop.start())).find() &&
                     stop.group().matches("(?i)discontinued|停止采购|不再采购") && tail.isBlank())) return true;
            }
        }
        return false;
    }

    private record Criterion(String key, List<String> targets, List<Pattern> patterns) {
        Check check(String evidence) {
            List<String> mentions = new ArrayList<>();
            String excerpt = "";
            boolean stopped = false;
            for (int i = 0; i < patterns.size(); i++) {
                var match = patterns.get(i).matcher(evidence);
                if (match.find()) {
                    if ("product".equals(key) && negative(evidence, patterns.get(i))) {
                        stopped = true;
                        excerpt = evidence;
                        continue;
                    }
                    mentions.add(targets.get(i));
                    if (excerpt.isEmpty()) {
                        excerpt = evidence.substring(Math.max(0, match.start() - 80), Math.min(evidence.length(), match.end() + 120)).strip();
                    }
                }
            }
            return new Check(key, targets, mentions, excerpt, stopped);
        }
    }
}
