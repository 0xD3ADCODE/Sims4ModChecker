package game.s4mc.service.model;

import game.s4mc.service.enums.Strategy;

public record Rule(String uuid, String service, String name, Strategy strategy, String pattern) {}