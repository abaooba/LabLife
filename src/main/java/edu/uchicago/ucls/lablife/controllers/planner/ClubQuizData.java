package edu.uchicago.ucls.lablife.controllers.planner;

import java.util.List;
import java.util.Map;

public final class ClubQuizData {

    private ClubQuizData() {}

    public static List<ClubQuizScorer.Question> questions() {
        return List.of(
                q("after-school", "Which activity sounds most exciting after school?", List.of(
                        a("Build something technical", tags("stem", "engineering", "coding"), 4, 3, 2, "high"),
                        a("Debate a big question", tags("debate", "politics", "humanities"), 5, 4, 3, "medium"),
                        a("Make art, music, or film", tags("creative", "arts", "media"), 2, 4, 2, "low"),
                        a("Help a community or cause", tags("service", "community", "justice"), 2, 5, 4, "medium"),
                        a("Play, strategize, or compete casually", tags("gaming", "strategy", "social"), 3, 4, 1, "low")
                )),
                q("mode", "Would you rather build, perform, debate, research, or organize?", List.of(
                        a("Build", tags("stem", "engineering", "coding", "robotics"), 4, 3, 2, "high"),
                        a("Perform or produce", tags("performing", "arts", "media", "creative"), 2, 5, 3, "medium"),
                        a("Debate", tags("debate", "law", "politics", "global"), 5, 4, 3, "high"),
                        a("Research", tags("research", "science", "writing", "academic"), 3, 2, 2, "medium"),
                        a("Organize people", tags("leadership", "service", "community"), 3, 5, 5, "medium")
                )),
                q("competitive", "How competitive are you?", List.of(
                        a("Very. I like tournaments and rankings.", tags("competition", "team"), 5, 4, 3, "high"),
                        a("Somewhat. Challenge is fun with a supportive group.", tags("collaboration", "academic"), 3, 4, 2, "medium"),
                        a("Not much. I want a low-pressure space.", tags("casual", "creative", "wellness"), 1, 3, 1, "low")
                )),
                q("environment", "Do you prefer structured or casual environments?", List.of(
                        a("Structured, with goals and deadlines", tags("competition", "academic", "leadership"), 5, 3, 4, "high"),
                        a("A mix of structure and exploration", tags("collaboration", "research", "creative"), 3, 4, 3, "medium"),
                        a("Casual and flexible", tags("casual", "social", "gaming", "arts"), 1, 4, 1, "low")
                )),
                q("leadership", "Would you rather lead a group or contribute behind the scenes?", List.of(
                        a("Lead and organize", tags("leadership", "service", "politics", "community"), 4, 5, 5, "medium"),
                        a("Contribute as a teammate", tags("collaboration", "team", "stem", "arts"), 3, 4, 2, "medium"),
                        a("Work independently with occasional check-ins", tags("independent", "research", "writing", "strategy"), 2, 2, 1, "low")
                )),
                q("topic", "Which topic could you talk about for hours?", List.of(
                        a("Science, medicine, or technology", tags("stem", "science", "health", "research"), 4, 3, 2, "high"),
                        a("Identity, culture, or belonging", tags("culture", "community", "justice"), 2, 5, 4, "medium"),
                        a("Government, law, economics, or global affairs", tags("politics", "business", "global", "law"), 5, 4, 4, "high"),
                        a("Stories, books, movies, or music", tags("creative", "media", "humanities", "arts"), 2, 3, 2, "low"),
                        a("Games, puzzles, strategy, or fitness", tags("gaming", "strategy", "fitness", "casual"), 3, 4, 1, "low")
                )),
                q("social", "What social energy sounds best?", List.of(
                        a("Big group energy", tags("social", "performing", "community"), 3, 5, 3, "medium"),
                        a("Small focused team", tags("team", "collaboration", "stem", "competition"), 4, 3, 2, "medium"),
                        a("Quiet independent work", tags("independent", "research", "writing", "book"), 2, 1, 1, "low")
                )),
                q("arts", "How do performing arts and creative production fit into your life?", List.of(
                        a("I want to be on stage or help produce shows", tags("performing", "theater", "arts", "social"), 2, 5, 3, "high"),
                        a("I prefer film, music, design, or publications", tags("media", "creative", "arts", "writing"), 2, 3, 2, "medium"),
                        a("I appreciate art, but it is not my main thing", tags("academic", "casual"), 2, 3, 1, "low")
                )),
                q("impact", "What kind of impact would feel meaningful?", List.of(
                        a("Protecting the environment or animals", tags("environment", "service", "animals"), 2, 4, 3, "medium"),
                        a("Mentoring, access, or global connection", tags("service", "global", "leadership", "community"), 3, 5, 4, "medium"),
                        a("Making school culture more inclusive", tags("justice", "culture", "community", "leadership"), 3, 5, 4, "medium"),
                        a("Building impressive skills for the future", tags("business", "stem", "competition", "academic"), 5, 3, 3, "high")
                )),
                q("commitment", "What time commitment feels realistic?", List.of(
                        a("High commitment is fine if I love it", tags("competition", "leadership", "academic"), 5, 4, 4, "high"),
                        a("Medium commitment, consistent but balanced", tags("collaboration", "service", "creative"), 3, 4, 3, "medium"),
                        a("Low commitment or drop-in friendly", tags("casual", "social", "gaming", "book"), 1, 3, 1, "low")
                ))
        );
    }

    public static List<ClubQuizScorer.Club> clubs() {
        return List.of(
                club("AI and Machine Learning Club", "Academic / STEM", "Explore machine learning ideas, tools, and projects with curious coders.", 3, 3, 2, "medium", "stem", "coding", "research", "academic"),
                club("American Computer Science League Club", "Academic / STEM", "Practice programming and computer science problem solving for ACSL contests.", 5, 3, 2, "high", "stem", "coding", "competition", "strategy"),
                club("American Rocketry Challenge", "Academic / STEM", "Design and test rockets in a hands-on engineering competition.", 5, 4, 3, "high", "stem", "engineering", "competition", "team"),
                club("Biology Club", "Academic / STEM", "Dig into living systems, labs, and biology topics beyond class.", 2, 3, 2, "medium", "stem", "science", "health", "academic"),
                club("Chemistry Club", "Academic / STEM", "Experiment, discuss chemistry, and connect class concepts to real problems.", 2, 3, 2, "medium", "stem", "science", "academic"),
                club("Chicago Youth Science Journal", "Academic / STEM", "Write and edit student science journalism and research communication.", 2, 2, 3, "medium", "science", "writing", "research", "media"),
                club("Code@Lab", "Academic / STEM", "Build coding projects with peers in a collaborative environment.", 3, 3, 2, "medium", "stem", "coding", "collaboration", "creative"),
                club("Debate", "Academic / STEM", "Research arguments and compete in fast, high-energy debate settings.", 5, 5, 3, "high", "debate", "competition", "politics", "humanities"),
                club("Economics Club", "Academic / STEM", "Talk markets, incentives, policy, and economic decision-making.", 3, 3, 2, "medium", "business", "politics", "academic"),
                club("Entrepreneurship Team", "Academic / STEM", "Create ventures, pitch ideas, and practice business leadership.", 4, 4, 5, "high", "business", "leadership", "creative", "competition"),
                club("Ethics Bowl", "Academic / STEM", "Discuss complex ethical cases with nuance, evidence, and teamwork.", 4, 4, 3, "medium", "humanities", "debate", "collaboration", "justice"),
                club("F1 in Schools", "Academic / STEM", "Blend engineering, design, branding, and racing competition.", 5, 4, 4, "high", "stem", "engineering", "business", "competition"),
                club("Girls Who Code", "Academic / STEM", "Learn coding in a supportive, identity-affirming STEM community.", 2, 4, 3, "medium", "stem", "coding", "community", "culture"),
                club("Math Team", "Academic / STEM", "Solve challenging math problems in a competition-focused team.", 5, 3, 2, "high", "stem", "competition", "academic", "strategy"),
                club("Mediclub", "Academic / STEM", "Explore medicine, health careers, and student interest in care fields.", 2, 3, 3, "medium", "health", "science", "service", "academic"),
                club("Mock Trial Team", "Academic / STEM", "Practice courtroom argument, legal strategy, and performance.", 5, 5, 4, "high", "law", "debate", "performing", "competition"),
                club("Model United Nations (MUN)", "Academic / STEM", "Represent countries, negotiate, and debate global issues.", 5, 5, 4, "high", "global", "politics", "debate", "leadership"),
                club("Physics Club", "Academic / STEM", "Explore physics ideas, experiments, and problem solving.", 2, 3, 2, "medium", "stem", "science", "academic"),
                club("Robotics", "Academic / STEM", "Build, code, and compete with robots as a technical team.", 5, 4, 3, "high", "stem", "robotics", "engineering", "competition", "team"),
                club("Science Olympiad", "Academic / STEM", "Prepare for science events that combine studying, building, and competition.", 5, 4, 3, "high", "stem", "science", "competition", "team"),
                club("Science Fair & Research", "Academic / STEM", "Design independent or team research projects for deeper investigation.", 3, 2, 2, "high", "research", "science", "independent", "academic"),
                club("Women in STEM (WiSTEM)", "Academic / STEM", "Build community, confidence, and representation in STEM.", 2, 4, 4, "medium", "stem", "community", "culture", "leadership"),

                club("ArtsFest", "Arts / Creative", "Celebrate and organize student creative work across mediums.", 2, 5, 4, "medium", "arts", "creative", "leadership", "social"),
                club("Beatmaking Club", "Arts / Creative", "Make beats, experiment with sound, and share music ideas.", 1, 3, 2, "low", "creative", "media", "arts", "casual"),
                club("Renaissance Art Board", "Arts / Creative", "Create and curate visual art for a student publication.", 2, 3, 3, "medium", "arts", "creative", "media"),
                club("Renaissance Lit Board", "Arts / Creative", "Read, edit, and publish student literary work.", 2, 2, 3, "medium", "writing", "creative", "humanities"),
                club("Thursday Afternoon Live", "Arts / Creative", "Join a social performance space for music, comedy, and creative showcases.", 2, 5, 3, "medium", "performing", "arts", "social", "creative"),
                club("U-High Film Society", "Arts / Creative", "Watch, discuss, and make meaning from films with other cinephiles.", 1, 4, 2, "low", "media", "creative", "humanities", "social"),
                club("U-High Theater Production Crew", "Arts / Creative", "Support performances through tech, design, and behind-the-scenes production.", 3, 5, 3, "high", "theater", "performing", "team", "creative"),

                club("Asian Students’ Association (ASA)", "Cultural / Community", "Build community around Asian identities, cultures, and student voice.", 1, 5, 4, "medium", "culture", "community", "social"),
                club("BRAVE", "Cultural / Community", "Connect around identity, advocacy, and belonging.", 2, 5, 4, "medium", "culture", "community", "justice"),
                club("Black Students’ Association (BSA)", "Cultural / Community", "Celebrate Black identity, community, and leadership.", 1, 5, 4, "medium", "culture", "community", "leadership"),
                club("Hindu Student Club", "Cultural / Community", "Share Hindu culture, community, and student experiences.", 1, 4, 3, "low", "culture", "community"),
                club("Intersectional Feminism", "Cultural / Community", "Discuss gender justice through an intersectional lens.", 2, 4, 4, "medium", "justice", "community", "leadership"),
                club("Jewish Students’ Association", "Cultural / Community", "Create community around Jewish culture, identity, and traditions.", 1, 4, 3, "low", "culture", "community"),
                club("Latinos Unidos", "Cultural / Community", "Celebrate Latinx culture, community, and student connection.", 1, 5, 4, "medium", "culture", "community", "social"),
                club("Muslim Students’ Association", "Cultural / Community", "Build community around Muslim identity, culture, and belonging.", 1, 4, 3, "low", "culture", "community"),
                club("Social Justice Committee", "Cultural / Community", "Work on equity, advocacy, and school/community change.", 3, 4, 5, "medium", "justice", "service", "leadership"),
                club("Spectrum", "Cultural / Community", "Support LGBTQ+ community, identity, and inclusion.", 1, 5, 4, "medium", "culture", "community", "justice"),
                club("Students with Disabilities Association", "Cultural / Community", "Build awareness, advocacy, and community around disability experiences.", 2, 4, 4, "medium", "community", "justice", "leadership"),

                club("Active Minds", "General Interest", "Promote mental health awareness and supportive student culture.", 2, 4, 4, "medium", "wellness", "service", "community"),
                club("Anime and Miyazaki", "General Interest", "Watch and discuss anime in a relaxed fan community.", 1, 4, 1, "low", "media", "casual", "social"),
                club("Book Club", "General Interest", "Read and discuss books in a cozy, low-pressure setting.", 1, 3, 1, "low", "book", "humanities", "casual"),
                club("Chess Club", "General Interest", "Play casual and competitive chess with strategic thinkers.", 3, 3, 1, "low", "strategy", "gaming", "competition"),
                club("Dungeons & Dragons", "General Interest", "Tell stories, roleplay, and strategize in campaigns.", 1, 5, 2, "low", "gaming", "creative", "social", "strategy"),
                club("E-Sports", "General Interest", "Play and compete in video games with teammates.", 4, 5, 2, "medium", "gaming", "competition", "team"),
                club("Finance Club", "General Interest", "Explore investing, markets, and financial decision-making.", 3, 3, 2, "medium", "business", "academic", "strategy"),
                club("Foreign Film Club", "General Interest", "Watch international films and talk culture, stories, and style.", 1, 3, 1, "low", "media", "global", "humanities", "casual"),
                club("Global Foods Club", "General Interest", "Explore culture and community through food.", 1, 5, 2, "low", "global", "culture", "social"),
                club("Grand Strategy", "General Interest", "Discuss strategy, geopolitics, and big historical decisions.", 3, 3, 2, "medium", "strategy", "politics", "global"),
                club("Ping Pong Club", "General Interest", "Play table tennis in a relaxed social setting.", 2, 4, 1, "low", "casual", "social", "fitness"),
                club("Political Discourse Club", "General Interest", "Talk politics and public issues with curiosity and respect.", 3, 4, 3, "medium", "politics", "debate", "humanities"),
                club("Powerlifting Club", "General Interest", "Train strength and build fitness with support.", 3, 4, 2, "medium", "fitness", "team", "wellness"),
                club("STAC: Save the Animal Club", "General Interest", "Support animal welfare and student-led awareness.", 2, 4, 3, "medium", "animals", "service", "community"),
                club("SCAN", "General Interest", "Join a student community around current issues and advocacy.", 2, 4, 3, "medium", "community", "justice", "service"),
                club("U-High Health and Fitness Club", "General Interest", "Explore health, movement, and wellness with peers.", 2, 4, 2, "low", "fitness", "wellness", "social"),

                club("Conservation Club", "Service / Leadership", "Work on conservation and environmental stewardship.", 2, 4, 4, "medium", "environment", "service", "leadership"),
                club("ENGin", "Service / Leadership", "Connect globally through language practice and service.", 2, 4, 3, "medium", "service", "global", "community"),
                club("Girl Up", "Service / Leadership", "Advocate for gender equity and global girls' rights.", 2, 4, 5, "medium", "service", "global", "justice", "leadership"),
                club("Global Issues Club", "Service / Leadership", "Discuss and act on global challenges.", 3, 4, 4, "medium", "global", "service", "politics"),
                club("Green Team", "Service / Leadership", "Make Lab more sustainable through environmental action.", 2, 4, 4, "medium", "environment", "service", "leadership"),
                club("Student Council", "Service / Leadership", "Represent classmates and shape school events and culture.", 4, 5, 5, "high", "leadership", "community", "politics"),
                club("Peer Leaders", "Service / Leadership", "Mentor and support younger students through leadership.", 3, 5, 5, "high", "leadership", "service", "community"),
                club("10th Grade Mentors", "Service / Leadership", "Help younger students adjust and feel connected.", 2, 5, 4, "medium", "leadership", "service", "community"),
                club("DEI Peer Facilitators", "Service / Leadership", "Facilitate conversations about inclusion, equity, and belonging.", 3, 5, 5, "medium", "justice", "leadership", "community")
        );
    }

    private static ClubQuizScorer.Question q(String id, String prompt, List<ClubQuizScorer.Answer> answers) {
        return new ClubQuizScorer.Question(id, prompt, answers);
    }

    private static ClubQuizScorer.Answer a(String label, Map<String, Integer> tags,
                                           int competitiveness, int social, int leadership, String commitment) {
        return new ClubQuizScorer.Answer(label, tags, competitiveness, social, leadership, commitment);
    }

    private static Map<String, Integer> tags(String... names) {
        java.util.LinkedHashMap<String, Integer> tags = new java.util.LinkedHashMap<>();
        for (String name : names) tags.put(name, 3);
        return tags;
    }

    private static ClubQuizScorer.Club club(String name, String category, String description,
                                            int competitiveness, int social, int leadership,
                                            String commitment, String... tags) {
        return new ClubQuizScorer.Club(name, category, List.of(tags), description,
                competitiveness, social, leadership, commitment);
    }
}
