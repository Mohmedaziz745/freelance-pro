package tn.freelance.matching.service;

import org.springframework.stereotype.Service;
import tn.freelance.matching.model.Freelancer;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Computes a match score for a freelancer against required skills.
 *
 * Score = (|matchedSkills| / |requiredSkills|) * 0.7
 *       + (averageRating / 5.0) * 0.3
 *
 * Range: [0.0, 1.0]
 *
 * This is the unit-testable core of the matching algorithm.
 */
@Service
public class ScoringService {

    private static final double SKILL_WEIGHT  = 0.7;
    private static final double RATING_WEIGHT = 0.3;
    private static final double MAX_RATING    = 5.0;

    /**
     * Compute score for a single freelancer.
     *
     * @param freelancer      the candidate
     * @param requiredSkills  skills required by the mission
     * @return score in [0.0, 1.0]
     */
    public double computeScore(Freelancer freelancer, List<String> requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return normalizedRating(freelancer.getAverageRating());
        }

        Set<String> freelancerSkillSet = freelancer.getSkillList().stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        long matched = requiredSkills.stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(freelancerSkillSet::contains)
                .count();

        double skillScore  = (double) matched / requiredSkills.size();
        double ratingScore = normalizedRating(freelancer.getAverageRating());

        return (skillScore * SKILL_WEIGHT) + (ratingScore * RATING_WEIGHT);
    }

    private double normalizedRating(double rating) {
        return Math.min(rating, MAX_RATING) / MAX_RATING;
    }
}
