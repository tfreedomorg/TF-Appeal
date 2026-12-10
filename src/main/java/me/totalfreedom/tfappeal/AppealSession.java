package me.totalfreedom.tfappeal;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * One player's appeal in progress: the form, the ban it is about, and the answers so far.
 * Questions whose condition doesn't hold are skipped everywhere, including when going back, so
 * changing an earlier answer simply hides any follow-up question that no longer applies.
 * Synchronized because Velocity can run two commands from the player at once.
 */
public final class AppealSession
{
    private final Map<String, String> answers = new LinkedHashMap<>();
    private final AppealTemplate template;
    private final BanRecord ban;

    public AppealSession(final AppealTemplate template, final BanRecord ban)
    {
        this.template = template;
        this.ban = ban;
    }

    public AppealTemplate template()
    {
        return template;
    }

    public BanRecord ban()
    {
        return ban;
    }

    /** The first question that applies and hasn't been answered; empty when the form is complete. */
    public synchronized Optional<AppealQuestion> currentQuestion()
    {
        return applicableQuestions().filter(question -> !answers.containsKey(question.key()))
                                    .findFirst();
    }

    /** The questions that apply and have answers, in form order. */
    public synchronized List<AppealQuestion> answeredQuestions()
    {
        return applicableQuestions().filter(question -> answers.containsKey(question.key()))
                                    .toList();
    }

    /**
     * The answer to the question with this key, as people should read it (choices spelled out).
     * Empty if that question doesn't apply or hasn't been answered. A stale answer, e.g. a rule
     * given before going back and switching from c to e, is never returned.
     */
    public synchronized Optional<String> answerFor(final String key)
    {
        return applicableQuestions().filter(question -> question.key().equals(key) && answers.containsKey(key))
                                    .findFirst()
                                    .map(question -> question.describe(answers.get(key)));
    }

    /** Answers the current question. False if the form is complete or the answer isn't acceptable. */
    public synchronized boolean answer(final String text)
    {
        final Optional<AppealQuestion> question = currentQuestion();
        if (question.isEmpty())
            return false;

        final Optional<String> accepted = question.get().accept(text);
        accepted.ifPresent(value -> answers.put(question.get().key(), value));
        return accepted.isPresent();
    }

    /** Un-answers the last answered question so it is asked again. False if nothing is answered yet. */
    public synchronized boolean back()
    {
        final List<AppealQuestion> answered = answeredQuestions();
        if (answered.isEmpty())
            return false;

        answers.remove(answered.getLast().key());
        return true;
    }

    private Stream<AppealQuestion> applicableQuestions()
    {
        return template.questions()
                       .stream()
                       .filter(question -> question.askIf().test(answers));
    }
}