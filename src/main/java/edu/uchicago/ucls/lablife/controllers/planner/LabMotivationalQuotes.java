package edu.uchicago.ucls.lablife.controllers.planner;

import java.time.LocalDate;
import java.util.List;

/**
 * 100 motivational quotes, bucketed by rarity. Each day, a rarity bucket is
 * chosen with weighted probability based on the date, then a specific quote
 * within that bucket is picked. Common picks display silently; rare picks
 * display a banner like "Legendary quote!" or "Mythic quote!".
 *
 * Bucket counts (total = 100):
 *   COMMON      — 60   weight 60   (no banner)
 *   UNCOMMON    — 25   weight 25   ("Uncommon quote!")
 *   RARE        — 10   weight 10   ("Rare quote!")
 *   LEGENDARY   —  4   weight  4   ("Legendary quote!")
 *   MYTHIC      —  1   weight  1   ("Mythic quote!")
 */
public final class LabMotivationalQuotes {

    public enum Rarity {
        COMMON   ("",                  "#888888", 60),
        UNCOMMON ("Uncommon quote!",   "#3a8f3a", 25),
        RARE     ("Rare quote!",       "#2a6fb5", 10),
        LEGENDARY("Legendary quote!",  "#b8860b",  4),
        MYTHIC   ("Mythic quote!",     "#7a1fa2",  1);

        public final String banner;
        public final String color;
        public final int    weight;

        Rarity(String banner, String color, int weight) {
            this.banner = banner;
            this.color  = color;
            this.weight = weight;
        }
    }

    public record DailyQuote(String text, Rarity rarity) {}

    // ── COMMON (60) ────────────────────────────────────────────────────────────
    private static final List<String> COMMON = List.of(
            "One assignment at a time.",
            "Small steps every day still get you across the Midway.",
            "Start before you feel ready.",
            "You don't have to finish it tonight — you just have to start it tonight.",
            "Done is better than perfect.",
            "Show up. The rest is easier than you think.",
            "Read the prompt twice. Save yourself an hour.",
            "Tired is okay. Quitting is optional.",
            "Today's effort is tomorrow's confidence.",
            "Your future self is watching — give them something to thank you for.",
            "Hard classes get easier in week three.",
            "Ask the question. Everyone else is wondering too.",
            "Sleep is a study tool.",
            "Write it down so your brain doesn't have to.",
            "Five minutes of focus beats an hour of scrolling.",
            "You're allowed to take breaks. You're not allowed to give up.",
            "Read the rubric before you start, not after you finish.",
            "Office hours exist for you. Use them.",
            "Cite as you go. Future-you will be grateful.",
            "If it scares you a little, it's probably worth doing.",
            "Drink water. Seriously.",
            "Tomorrow's quiz is studied for today.",
            "Hyde Park has a coffee shop for every mood.",
            "The Midway is shorter when you're not late.",
            "Re-reading isn't studying. Practice problems are.",
            "Bring a snack. Always.",
            "Walk between classes — your back will thank you.",
            "The hard chapters are the ones that matter.",
            "If you can explain it, you understand it.",
            "Make the messy first draft. Polish later.",
            "Procrastination is just paying interest on your time.",
            "Your laptop is a tool, not a distraction. Choose.",
            "If you're confused, you're learning.",
            "Reach out — Peer Leaders and Maroon Keys exist for a reason.",
            "Your worst draft is still farther than a blank page.",
            "Cap your screens before bed.",
            "The C-wing is a maze on day one and a map by day thirty.",
            "Don't compare your chapter one to someone else's chapter ten.",
            "Email the teacher. They want to hear from you.",
            "Eat actual food before the test.",
            "Highlight less. Recall more.",
            "Effort compounds.",
            "If a friend would be proud, you're probably doing fine.",
            "Bad days end. Push through this one.",
            "Lab is hard for a reason — and you're up to it.",
            "Schedule the hard thing first.",
            "Phones face-down for one hour. Try it.",
            "Plan tomorrow before you sleep tonight.",
            "Your handwriting will improve if you let it.",
            "Take the long way through Sasaki Garden once a week.",
            "Be the classmate you wish you had.",
            "If you forgot, ask. If they forgot, remind them.",
            "Practice tests beat re-reading every time.",
            "Pack your bag the night before.",
            "Lay out tomorrow's clothes. Free brainpower.",
            "Drink water before coffee.",
            "Don't read the comments — read the rubric.",
            "Hard work in private becomes confidence in public.",
            "Save your work. Twice.",
            "Your story isn't behind. It's just early."
    );

    // ── UNCOMMON (25) ──────────────────────────────────────────────────────────
    private static final List<String> UNCOMMON = List.of(
            "The expert in anything was once a beginner. — Helen Hayes",
            "It always seems impossible until it's done. — Nelson Mandela",
            "The best way out is always through. — Robert Frost",
            "Whether you think you can or you think you can't — you're right. — Henry Ford",
            "Success is the sum of small efforts repeated day in and day out. — Robert Collier",
            "Don't watch the clock; do what it does — keep going. — Sam Levenson",
            "We are what we repeatedly do. Excellence, then, is not an act, but a habit. — Aristotle",
            "Education is not the filling of a pail, but the lighting of a fire. — W. B. Yeats",
            "The future depends on what you do today. — Mahatma Gandhi",
            "You miss 100% of the shots you don't take. — Wayne Gretzky",
            "Quality is not an act, it is a habit. — Aristotle",
            "Start where you are. Use what you have. Do what you can. — Arthur Ashe",
            "An investment in knowledge pays the best interest. — Benjamin Franklin",
            "The journey of a thousand miles begins with a single step. — Lao Tzu",
            "Genius is one percent inspiration and ninety-nine percent perspiration. — Thomas Edison",
            "If you fail to plan, you are planning to fail. — Benjamin Franklin",
            "Discipline is the bridge between goals and accomplishment. — Jim Rohn",
            "Don't be afraid to give up the good to go for the great. — John D. Rockefeller",
            "Whatever you are, be a good one. — Abraham Lincoln",
            "You don't have to be great to start, but you have to start to be great. — Zig Ziglar",
            "Believe you can and you're halfway there. — Theodore Roosevelt",
            "Strive not to be a success, but rather to be of value. — Albert Einstein",
            "The only way to do great work is to love what you do. — Steve Jobs",
            "Success is not final, failure is not fatal: it is the courage to continue that counts. — Winston Churchill",
            "What you do every day matters more than what you do once in a while. — Gretchen Rubin"
    );

    // ── RARE (10) ──────────────────────────────────────────────────────────────
    private static final List<String> RARE = List.of(
            "Education is the most powerful weapon which you can use to change the world. — Nelson Mandela",
            "We do not learn from experience. We learn from reflecting on experience. — John Dewey",
            "I have not failed. I've just found 10,000 ways that won't work. — Thomas Edison",
            "The mind is not a vessel to be filled, but a fire to be kindled. — Plutarch",
            "It is during our darkest moments that we must focus to see the light. — Aristotle",
            "There is no greater agony than bearing an untold story inside you. — Maya Angelou",
            "The unexamined life is not worth living. — Socrates",
            "The cure for boredom is curiosity. There is no cure for curiosity. — Dorothy Parker",
            "I am still learning. — Michelangelo, age 87",
            "Live as if you were to die tomorrow. Learn as if you were to live forever. — Mahatma Gandhi"
    );

    // ── LEGENDARY (4) ──────────────────────────────────────────────────────────
    private static final List<String> LEGENDARY = List.of(
            "Education is not preparation for life; education is life itself. — John Dewey, Lab's founder",
            "Twenty years from now you will be more disappointed by the things that you didn't do than by the ones you did. So throw off the bowlines. Sail away from the safe harbor. — Mark Twain",
            "Do not go where the path may lead, go instead where there is no path and leave a trail. — Ralph Waldo Emerson",
            "Our greatest glory is not in never falling, but in rising every time we fall. — Confucius"
    );

    // ── MYTHIC (1) ─────────────────────────────────────────────────────────────
    private static final List<String> MYTHIC = List.of(
            "I find that the harder I work, the more luck I seem to have. — Thomas Jefferson"
    );

    private LabMotivationalQuotes() {}

    public static DailyQuote quoteForDate(LocalDate date) {
        long epoch = date.toEpochDay();

        // Pick a rarity bucket using a date-seeded weighted draw.
        long rarityRoll = Math.floorMod(epoch * 2862933555777941757L + 3037000493L, 100);
        Rarity rarity = pickRarity((int) rarityRoll);

        List<String> bucket = bucketFor(rarity);
        // Pick a quote within the bucket using a different date-seeded mix so two
        // adjacent days landing in the same bucket don't pick the same quote.
        long indexRoll = Math.floorMod(epoch * 6364136223846793005L + 1442695040888963407L, bucket.size());
        String text = bucket.get((int) indexRoll);

        return new DailyQuote(text, rarity);
    }

    private static Rarity pickRarity(int roll) {
        int cumulative = 0;
        for (Rarity r : Rarity.values()) {
            cumulative += r.weight;
            if (roll < cumulative) return r;
        }
        return Rarity.COMMON;
    }

    private static List<String> bucketFor(Rarity r) {
        return switch (r) {
            case COMMON    -> COMMON;
            case UNCOMMON  -> UNCOMMON;
            case RARE      -> RARE;
            case LEGENDARY -> LEGENDARY;
            case MYTHIC    -> MYTHIC;
        };
    }
}