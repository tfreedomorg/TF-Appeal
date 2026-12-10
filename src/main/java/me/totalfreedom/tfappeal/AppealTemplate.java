package me.totalfreedom.tfappeal;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import com.velocitypowered.api.proxy.Player;

/**
 * An appeal form: its name, the forum topic with the full rules (guidePath), the questions asked
 * in game, and postItems, which lay the forum post out exactly like the forum's own template so
 * staff see the format they're used to.
 */
public record AppealTemplate(String name, String guidePath, List<AppealQuestion> questions, List<AppealPostItem> postItems)
{
    /** Forum topic 50: the regular ban appeal. */
    public static final AppealTemplate BAN_APPEAL = new AppealTemplate("Ban appeal", "/t/50",
        List.of(
            AppealQuestion.text("when", "When I was banned",
                "When were you banned? A rough date and time is fine."),
            AppealQuestion.text("activity", "What I was doing",
                "What were you doing when you were banned? (chatting, building, WorldEdit, ...)"),
            AppealQuestion.choice("why", "Why I think I was banned", "Why do you think you were banned?", List.of(
                new AppealChoice("a", "I didn't break any rule",
                    "I don't know because I did not violate any rule as noted in the server conduct policy."),
                new AppealChoice("b", "Banned while offline 24h+, or on my first login",
                    "I don't know because I was banned while offline for more than 24 hours or it was my first login to the server."),
                new AppealChoice("c", "I broke a rule, and the ban was fair",
                    "I did violate one of the conduct rules and was fairly banned (state which one)."),
                new AppealChoice("d", "I broke a rule, but shouldn't have been banned",
                    "I did violate one of the conduct rules but shouldn't have been banned (state which one)"),
                new AppealChoice("e", "I don't knkow, or something else",
                    "I don't know or other (include explanation)."))),
            AppealQuestion.text("rule", "Rule I broke", "Which rule did you break?")
                          .onlyIf(answered("why", "c", "d")),
            AppealQuestion.text("explain", "What happened", "Explain what happened.")
                          .onlyIf(answered("why", "e")),
            AppealQuestion.text("mods", "Client mods or hacks", "Do you use any client mods or hacks? If so, which?")
                          .onlyIf(answered("why", "a", "b", "d", "e")),
            AppealQuestion.text("told", "What the admin told me",
                "What did the admin tell you before the ban, if anything? Type \"nothing\" if they said nothing."),
            AppealQuestion.agreement("agree", "Agrees to the conduct policy",
                "Have you read the server conduct policy, and do you agree to follow it?")),
        List.of(
            new AppealPostItem("Your Minecraft name and the IP you use to login to the server.",
                (player, session) -> String.format("%s\nIP: not posted publicly; staff can look it up from this Minecraft account.", player.getUsername())),
            new AppealPostItem("The date and time you were banned.", answer("when")),
            new AppealPostItem("What type of activity you were doing at the time of the ban.", answer("activity")),
            new AppealPostItem("Why do you think you were banned?", AppealTemplate::whyAnswer),
            new AppealPostItem("If you answered a, b, d, e above, do you use any client mods or hacks? If yes, which ones?", answer("mods")),
            new AppealPostItem("Which admin banned you, and what were you told (if anything) before the ban occurred?",
                (player, session) -> String.format("%s\n%s",
                    session.ban().bannedBy().orElse("Unknown"),
                    session.answerFor("told").orElse("N/A"))),
            new AppealPostItem("Have you reviewed and agree to the server conduct policy (yes or no)?", answer("agree"))));

    /** Forum topic 51: the permanent ban release form, also used for /banip bans. */
    public static final AppealTemplate PERMBAN_RELEASE = new AppealTemplate("Permban release request", "/t/51",
        List.of(
            AppealQuestion.text("discord", "Discord username",
                "What is your Discord username (not your nickname)? Type \"none\" if you don't have one."),
            AppealQuestion.text("when", "When I was permbanned", "Roughly when were you permbanned?"),
            AppealQuestion.text("reason", "Why I was permbanned",
                "Why were you permbanned? Be honest, and apologise if you should."),
            AppealQuestion.agreement("agree", "Agrees to the rules and release conditions",
                "Do you agree to follow the server rules and the forum posting guidelines, and to the release conditions in the full form?")),
        List.of(
            new AppealPostItem("Minecraft name:", (player, session) -> player.getUsername()),
            new AppealPostItem("Discord username and discriminator (username, not nickname) (if any):", answer("discord")),
            new AppealPostItem("Approximate date of perm ban:", answer("when")),
            new AppealPostItem("Reason for perm ban:", answer("reason")),
            new AppealPostItem("Do you agree to follow our server rules and the rules in place on the forum, and all conditions stated above?", answer("agree")),
            new AppealPostItem("Please provide the one IP that you will be using to login to the server.",
                (player, session) -> "Not posted publicly; staff can look it up from the Minecraft account above.")));

    public static AppealTemplate forBan(final BanRecord ban)
    {
        return ban.usesPermbanForm() ? PERMBAN_RELEASE : BAN_APPEAL;
    }

    /**
     * True when the question under key was answered with one of values. Uses Optional because
     * Set.contains(null) throws, and an earlier question may not have been answered yet.
     */
    private static Predicate<Map<String, String>> answered(final String key, final String... values)
    {
        final Set<String> accepted = Set.of(values);
        return answers -> Optional.ofNullable(answers.get(key))
                                  .filter(accepted::contains)
                                  .isPresent();
    }

    /** Fills a post item with one answer, or "N/A" when that question didn't apply. */
    private static BiFunction<Player, AppealSession, String> answer(final String key)
    {
        return (player, session) -> session.answerFor(key).orElse("N/A");
    }

    /** Item 4 of the ban appeal: the a-e choice, followed by the rule or explanation if one was asked for. */
    private static String whyAnswer(final Player player, final AppealSession session)
    {
        final String choice = session.answerFor("why").orElse("N/A");
        return session.answerFor("rule")
                      .or(() -> session.answerFor("explain"))
                      .map(detail -> String.format("%s\n%s", choice, detail))
                      .orElse(choice);
    }
}