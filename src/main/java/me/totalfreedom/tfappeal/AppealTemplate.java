package me.totalfreedom.tfappeal;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** An appeal form: its name, the forum topic with the full rules (guidePath), and its questions. */
public record AppealTemplate(String name, String guidePath, List<AppealQuestion> questions)
{
    /** Forum topic 50: the regular ban appeal. */
    public static final AppealTemplate BAN_APPEAL = new AppealTemplate("Ban appeal", "/t/50", List.of(
        AppealQuestion.text("when", "When I was banned",
            "When were you banned? A rough date and time is fine."),
        AppealQuestion.text("activity", "What I was doing",
            "What were you doing when you were banned? (chatting, building, WorldEdit, ...)"),
        AppealQuestion.choice("why", "Why I think I was banned", "Why do you think you were banned?", List.of(
            new AppealChoice("a", "I did not break any rule in the conduct policy"),
            new AppealChoice("b", "I was banned while offline for over 24 hours, or on my first login"),
            new AppealChoice("c", "I broke a rule and the ban was fair"),
            new AppealChoice("d", "I broke a rule but should not have been banned"),
            new AppealChoice("e", "I don't know, or something else"))),
        AppealQuestion.text("rule", "Rule I broke", "Which rule did you break?")
                      .onlyIf(answered("why", "c", "d")),
        AppealQuestion.text("explain", "What happened", "Explain what happened.")
                      .onlyIf(answered("why", "e")),
        AppealQuestion.text("mods", "Client mods or hacks", "Do you use any client mods or hacks? If so, which?")
                      .onlyIf(answered("why", "a", "b", "d", "e")),
        AppealQuestion.text("told", "What the admin told me",
            "What did the admin tell you before the ban, if anything? Type \"nothing\" if they said nothing."),
        AppealQuestion.agreement("agree", "Agrees to the conduct policy",
            "Have you read the server conduct policy, and do you agree to follow it?")));

    /** Forum topic 51: the permanent ban release form, also used for /banip bans. */
    public static final AppealTemplate PERMBAN_RELEASE = new AppealTemplate("Permban release request", "/t/51", List.of(
        AppealQuestion.text("discord", "Discord username",
            "What is your Discord username (not your nickname)? Type \"none\" if you don't have one."),
        AppealQuestion.text("when", "When I was permbanned", "Roughly when were you permbanned?"),
        AppealQuestion.text("reason", "Why I was permbanned",
            "Why were you permbanned? Be honest, and apologise if you should."),
        AppealQuestion.agreement("agree", "Agrees to the rules and release conditions",
            "Do you agree to follow the server rules and the forum posting guidelines, and to the release conditions in the full form?")));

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
}