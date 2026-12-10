package me.totalfreedom.tfappeal;

import com.velocitypowered.api.proxy.Player;

import java.util.function.BiFunction;

/** One numbered item of a forum template: the template's question, and how to fill in its answer. */
public record AppealPostItem(String question, BiFunction<Player, AppealSession, String> answer) {}