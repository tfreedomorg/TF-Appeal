package me.totalfreedom.tfappeal;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * One question of an appeal form. With no choices it takes free text; with answer choices the answer
 * must be one of them; an agreement question only accepts "yes". askIf decides, from the answers
 * so far, whether the question applies at all (e.g. "which rule?" only after choosing c or d)
 */
public record AppealQuestion(String key, String label, String prompt, List<AppealChoice> choices,
                             boolean isAgreement, Predicate<Map<String, String>> askIf)
{
    public static AppealQuestion text(final String key, final String label, final String prompt)
    {
        return new AppealQuestion(key, label, prompt, List.of(), false, answers -> true);
    }

    public static AppealQuestion choice(final String key, final String label, final String prompt,
                                        final List<AppealChoice> choices)
    {
        return new AppealQuestion(key, label, prompt, choices, false, answers -> true);
    }

    public static AppealQuestion agreement(final String key, final String label, final String prompt)
    {
        return new AppealQuestion(key, label, prompt, List.of(), true, answers -> true);
    }

    /** This question, asked only when the condition holds for the answers given so far. */
    public AppealQuestion onlyIf(final Predicate<Map<String, String>> condition)
    {
        return new AppealQuestion(key, label, prompt, choices, isAgreement, condition);
    }

    /**
     * Checks an answer. Returns what to store, or empty if it isn't acceptable: an unknown
     * choice, or anything but "yes" to an agreement.
     */
    public Optional<String> accept(final String answer)
    {
        if (isAgreement)
            return answer.equalsIgnoreCase("yes") ? Optional.of("Yes") : Optional.empty();
        if (choices.isEmpty())
            return Optional.of(answer);
        return choices.stream()
                      .map(AppealChoice::answer)
                      .filter(answer::equalsIgnoreCase)
                      .findFirst();
    }

    /** A stored answer as people should read it: "c) I did violate one of the conduct rules..." rather than "c". */
    public String describe(final String answer)
    {
        return choices.stream()
                      .filter(choice -> choice.answer().equals(answer))
                      .findFirst()
                      .map(choice -> String.format("%s. %s", choice.answer(), choice.label()))
                      .orElse(answer);
    }
}