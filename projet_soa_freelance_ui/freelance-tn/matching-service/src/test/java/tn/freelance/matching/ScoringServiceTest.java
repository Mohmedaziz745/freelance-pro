package tn.freelance.matching;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.freelance.matching.model.Freelancer;
import tn.freelance.matching.service.ScoringService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ScoringServiceTest {

    private ScoringService scoringService;

    @BeforeEach
    void setUp() {
        scoringService = new ScoringService();
    }

    @Test
    void perfectMatch_allSkillsMatchHighRating() {
        Freelancer f = Freelancer.builder()
                .name("Alice")
                .email("alice@test.com")
                .skills("Java,Spring,Docker")
                .averageRating(5.0)
                .build();

        double score = scoringService.computeScore(f, List.of("Java", "Spring", "Docker"));

        // 100% skills (0.7) + 100% rating (0.3) = 1.0
        assertThat(score).isCloseTo(1.0, within(0.001));
    }

    @Test
    void partialMatch_halfSkillsZeroRating() {
        Freelancer f = Freelancer.builder()
                .name("Bob")
                .email("bob@test.com")
                .skills("Java,Python")
                .averageRating(0.0)
                .build();

        double score = scoringService.computeScore(f, List.of("Java", "Spring", "Docker", "Python"));

        // 2/4 skills = 0.5 * 0.7 = 0.35, rating = 0 → 0.35
        assertThat(score).isCloseTo(0.35, within(0.001));
    }

    @Test
    void noMatchingSkills_onlyRating() {
        Freelancer f = Freelancer.builder()
                .name("Carol")
                .email("carol@test.com")
                .skills("PHP,Ruby")
                .averageRating(4.0)
                .build();

        double score = scoringService.computeScore(f, List.of("Java", "Spring"));

        // 0 skills * 0.7 = 0, rating = 4/5 * 0.3 = 0.24
        assertThat(score).isCloseTo(0.24, within(0.001));
    }

    @Test
    void noRequiredSkills_onlyRatingContributes() {
        Freelancer f = Freelancer.builder()
                .name("Dan")
                .email("dan@test.com")
                .skills("Java")
                .averageRating(2.5)
                .build();

        double score = scoringService.computeScore(f, List.of());

        // 2.5/5 = 0.5
        assertThat(score).isCloseTo(0.5, within(0.001));
    }

    @Test
    void caseInsensitiveSkillMatching() {
        Freelancer f = Freelancer.builder()
                .name("Eve")
                .email("eve@test.com")
                .skills("JAVA,spring boot,docker")
                .averageRating(3.0)
                .build();

        double score = scoringService.computeScore(f, List.of("java", "Spring Boot", "Docker"));

        // all 3 match → 1.0 * 0.7 + (3/5) * 0.3 = 0.7 + 0.18 = 0.88
        assertThat(score).isCloseTo(0.88, within(0.001));
    }

    @Test
    void scoreIsAlwaysBetweenZeroAndOne() {
        Freelancer f = Freelancer.builder()
                .name("Frank")
                .email("frank@test.com")
                .skills("Java,Spring,Docker,Kubernetes,Kafka")
                .averageRating(5.0)
                .build();

        double score = scoringService.computeScore(f, List.of("Java"));

        assertThat(score).isBetween(0.0, 1.0);
    }
}
