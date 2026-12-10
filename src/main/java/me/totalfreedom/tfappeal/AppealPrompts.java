package me.totalfreedom.tfappeal;

import com.velocitypowered.api.proxy.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

/** Chat messages for the step-by-step appeal: each question with its buttons, and the final preview. */
public final class AppealPrompts
{
    private AppealPrompts() {}

    public static void showStart(final Player player, final AppealSession session, final String guideUrl)
    {
        player.sendMessage(Component.text(String.format(
                "%s: answer a few questions and it will be posted on the forum for you. "
                    + "Your name and ban details are added automatically. ", session.template().name()),
                NamedTextColor.GOLD)
              .append(Component.text("[Read the full form]", NamedTextColor.AQUA)
                               .clickEvent(ClickEvent.openUrl(guideUrl))));
        show(player, session);
    }

    /** Shows the current question, or the preview once every question is answered. */
    public static void show(final Player player, final AppealSession session)
    {
        session.currentQuestion()
               .ifPresentOrElse(
                    question -> showQuestion(player, session, question),
                    () -> showPreview(player, session));
    }

    private static void showQuestion(final Player player, final AppealSession session, final AppealQuestion question)
    {
        player.sendMessage(Component.text(String.format("Question %d: ", session.answeredQuestions().size() + 1), NamedTextColor.GOLD)
                                    .append(Component.text(question.prompt(), NamedTextColor.WHITE)));

        if (question.isAgreement())
            player.sendMessage(button("[Yes, I agree]", "/appeal yes", NamedTextColor.GREEN));
        else if (!question.choices().isEmpty())
            question.choices()
                    .forEach(choice -> player.sendMessage(button(
                        String.format("[%s] %s", choice.answer(), choice.label()),
                        String.format("/appeal %s", choice.answer()),
                        NamedTextColor.AQUA)));
        else
            player.sendMessage(Component.text("Type /appeal <your answer>", NamedTextColor.GRAY)
                                        .clickEvent(ClickEvent.suggestCommand("/appeal ")));

        player.sendMessage(controls());
    }

    private static void showPreview(final Player player, final AppealSession session)
    {
        player.sendMessage(Component.text("Your appeal:", NamedTextColor.GOLD));
        session.answeredQuestions()
               .forEach(question -> player.sendMessage(answerLine(session, question)));
        player.sendMessage(button("[Submit]", "/appeal submit", NamedTextColor.GREEN)
                                .append(Component.space())
                                .append(controls()));
    }

    /** One line of the preview, e.g. "Why I think I was banned: c) I broke a rule and the ban was fair". */
    private static Component answerLine(final AppealSession session, final AppealQuestion question)
    {
        final String answer = question.describe(session.answerFor(question));
        return Component.text(String.format("%s: ", question.label()), NamedTextColor.YELLOW)
                        .append(Component.text(answer, NamedTextColor.WHITE));
    }

    private static Component controls()
    {
        return button("[Back]", "/appeal back", NamedTextColor.GRAY)
            .append(Component.space())
            .append(button("[Cancel]", "/appeal cancel", NamedTextColor.RED));
    }

    private static Component button(final String label, final String command, final NamedTextColor color)
    {
        return Component.text(label, color)
                        .clickEvent(ClickEvent.runCommand(command));
    }
}