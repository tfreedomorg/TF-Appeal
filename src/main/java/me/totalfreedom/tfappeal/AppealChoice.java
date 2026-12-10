package me.totalfreedom.tfappeal;

/** One option of a multiple-choice question: what the player types (e.g. "c") and what it means. */
public record AppealChoice(String answer, String label) {}