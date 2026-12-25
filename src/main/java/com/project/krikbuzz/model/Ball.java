package com.project.krikbuzz.model;

public record Ball(String type, long seq, int cycle, int innings, int over, int ball,
                   String batter, String bowler, int runs, String extraType,
                   int extraRuns, boolean wicket, String commentary) {}