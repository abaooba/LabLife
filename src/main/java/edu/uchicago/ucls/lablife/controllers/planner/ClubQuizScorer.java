package edu.uchicago.ucls.lablife.controllers.planner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ClubQuizScorer {

    private ClubQuizScorer() {}

    public record Club(String name, String category, List<String> tags, String description,
                       int competitiveness, int socialLevel, int leadershipOpportunities,
                       String commitment) {}

    public record Answer(String label, Map<String, Integer> tagWeights,
                         int competitiveness, int socialLevel, int leadership,
                         String commitment) {}

    public record Question(String id, String prompt, List<Answer> answers) {}

    public record Result(Club club, int percent, String why, int rawScore, List<String> matchedTags) {}

    public static List<Result> score(List<Club> clubs, List<Answer> answers) {
        Map<String, Integer> desiredTags = new HashMap<>();
        int desiredCompetition = 0;
        int desiredSocial = 0;
        int desiredLeadership = 0;
        Map<String, Integer> commitmentCounts = new HashMap<>();

        for (Answer answer : answers) {
            if (answer == null) continue;
            answer.tagWeights().forEach((tag, points) ->
                    desiredTags.merge(tag.toLowerCase(), points, Integer::sum));
            desiredCompetition += answer.competitiveness();
            desiredSocial += answer.socialLevel();
            desiredLeadership += answer.leadership();
            commitmentCounts.merge(answer.commitment(), 1, Integer::sum);
        }

        int answered = Math.max(1, (int) answers.stream().filter(a -> a != null).count());
        int avgCompetition = Math.round((float) desiredCompetition / answered);
        int avgSocial = Math.round((float) desiredSocial / answered);
        int avgLeadership = Math.round((float) desiredLeadership / answered);
        String preferredCommitment = commitmentCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("medium");

        List<ScoredClub> scored = new ArrayList<>();
        for (Club club : clubs) {
            int score = 0;
            List<String> matchedTags = new ArrayList<>();

            // Recommendation logic: exact interest/tag overlap is the strongest signal.
            for (String tag : club.tags()) {
                Integer tagScore = desiredTags.get(tag.toLowerCase());
                if (tagScore != null) {
                    score += tagScore * 6;
                    matchedTags.add(tag);
                }
            }

            score += closeness(avgCompetition, club.competitiveness()) * 4;
            score += closeness(avgSocial, club.socialLevel()) * 4;
            score += closeness(avgLeadership, club.leadershipOpportunities()) * 3;
            if (preferredCommitment.equalsIgnoreCase(club.commitment())) score += 12;

            scored.add(new ScoredClub(club, score, matchedTags));
        }

        int max = scored.stream().mapToInt(ScoredClub::score).max().orElse(1);
        return scored.stream()
                .sorted(Comparator.comparingInt(ScoredClub::score).reversed())
                .limit(3)
                .map(item -> {
                    int percent = Math.max(62, Math.min(99, Math.round((float) item.score() / max * 96)));
                    return new Result(item.club(), percent,
                            explanation(item.club(), item.matchedTags(), avgCompetition, avgSocial,
                                    avgLeadership, preferredCommitment),
                            item.score(), item.matchedTags());
                })
                .collect(Collectors.toList());
    }

    public static Map<String, Integer> interestProfile(List<Answer> answers) {
        Map<String, Integer> tags = new LinkedHashMap<>();
        for (Answer answer : answers) {
            if (answer == null) continue;
            answer.tagWeights().forEach((tag, points) -> tags.merge(tag, points, Integer::sum));
        }
        return tags.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }

    private static int closeness(int desired, int actual) {
        return Math.max(0, 5 - Math.abs(desired - actual));
    }

    private static String explanation(Club club, List<String> matchedTags,
                                      int competition, int social, int leadership, String commitment) {
        String interests = matchedTags.isEmpty()
                ? "your broader preferences"
                : matchedTags.stream().limit(3).collect(Collectors.joining(", "));
        String socialText = social >= 4 ? "social, people-centered spaces"
                : social <= 2 ? "focused or independent environments"
                : "balanced team settings";
        String competitionText = competition >= 4 ? "challenge and competition"
                : competition <= 2 ? "low-pressure exploration"
                : "a healthy mix of structure and curiosity";
        String leadershipText = leadership >= 4 ? "and you seem ready for leadership opportunities"
                : "while still leaving room to contribute at your own pace";
        return "You matched because of your interest in " + interests + ", your preference for "
                + socialText + ", and your comfort with " + competitionText + " " + leadershipText
                + ". " + club.name() + " is also a " + club.commitment() + "-commitment fit.";
    }

    private record ScoredClub(Club club, int score, List<String> matchedTags) {}
}
