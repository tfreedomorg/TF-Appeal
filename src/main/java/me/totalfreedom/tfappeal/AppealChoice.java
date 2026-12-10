package me.totalfreedom.tfappeal;

/** One option of a multiple-choice question: what the player types (e.g. "c"), the short text on
 * the in-game button, and the forum template's full wording, which is used everywhere else. */
public record AppealChoice(String answer, String buttonLabel, String label) {}